package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.dto.CalendarEntryDTO;
import ar.edu.itba.paw.model.dto.CalendarMonthDTO;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;

@Service
@Transactional(readOnly = true)
public class CalendarServiceImpl implements CalendarService {

    private final UserService userService;
    private final ReservationService reservationService;
    private final RecurringReservationService recurringReservationService;

    @Autowired
    public CalendarServiceImpl(
            final UserService userService,
            final ReservationService reservationService,
            final RecurringReservationService recurringReservationService
    ) {
        this.userService = userService;
        this.reservationService = reservationService;
        this.recurringReservationService = recurringReservationService;
    }

    @Override
    public CalendarMonthDTO getMonth(final long userId, final YearMonth month, final ZoneId zone,
                                     final CalendarRole role, final ReservationState state) {
        final User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        final OffsetDateTime from = month.atDay(1).atStartOfDay(zone).toOffsetDateTime();
        final OffsetDateTime to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toOffsetDateTime();

        final OffsetDateTime now = OffsetDateTime.now();
        final List<CalendarEntryDTO> entries = new ArrayList<>();
        for (final Reservation reservation : reservationService.findByUserBetween(user, from, to, state, role)) {
            entries.add(new CalendarEntryDTO(roleOf(user, reservation.getTutor().getId()),
                    reservation.getTimeStart(), reservation.getTimeEnd(), reservation, null));
        }
        final LocalDate lastUtcDay = to.withOffsetSameInstant(ZoneOffset.UTC).toLocalDate().plusDays(1);
        for (final RecurringReservation series
                : recurringReservationService.findActiveByUser(user, role, state, lastUtcDay)) {
            entries.addAll(occurrencesOf(user, series, from, to, lastUtcDay, now));
        }

        final Map<LocalDate, List<CalendarEntryDTO>> byDay = new TreeMap<>();
        entries.stream()
                .sorted(Comparator.comparing(CalendarEntryDTO::getStart))
                .forEach(entry -> byDay
                        .computeIfAbsent(entry.getStart().atZoneSameInstant(zone).toLocalDate(), d -> new ArrayList<>())
                        .add(entry));

        final Map<Long, List<Reservation>> conflicts = role == CalendarRole.STUDENT || state == ReservationState.CONFIRMED
                ? Collections.emptyMap()
                : recurringReservationService.getPendingConflictsForTutor(userId);
        return new CalendarMonthDTO(month, byDay, conflicts);
    }

    private static CalendarRole roleOf(final User user, final long tutorId) {
        return tutorId == user.getUserId() ? CalendarRole.TUTOR : CalendarRole.STUDENT;
    }

    /** The dated classes of a weekly series starting in {@code [from, to)}; the series is stored in UTC. */
    private static List<CalendarEntryDTO> occurrencesOf(final User user, final RecurringReservation series,
                                                        final OffsetDateTime from, final OffsetDateTime to,
                                                        final LocalDate lastUtcDay, final OffsetDateTime now) {
        final WeeklyTimeRange range = series.toWeeklyTimeRange();
        final CalendarRole role = roleOf(user, series.getTutor().getId());
        final List<CalendarEntryDTO> occurrences = new ArrayList<>();
        for (LocalDate day = from.withOffsetSameInstant(ZoneOffset.UTC).toLocalDate().minusDays(1);
             !day.isAfter(lastUtcDay); day = day.plusDays(1)) {
            if (!range.fallsOn(day) || day.isBefore(series.getFirstClassDate())) {
                continue;
            }
            final OffsetDateTime start = range.startOn(day, ZoneOffset.UTC);
            final boolean inWindow = !start.isBefore(from) && start.isBefore(to);
            final boolean stillAhead = series.getState() != ReservationState.PENDING || start.isAfter(now);
            if (inWindow && stillAhead) {
                occurrences.add(new CalendarEntryDTO(role, start, range.endOn(day, ZoneOffset.UTC), null, series));
            }
        }
        return occurrences;
    }
}
