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
import ar.edu.itba.paw.model.dto.PageDTO;

@Service
@Transactional(readOnly = true)
public class CalendarServiceImpl implements CalendarService {

    private final ReservationService reservationService;
    private final RecurringReservationService recurringReservationService;

    @Autowired
    public CalendarServiceImpl(
            final ReservationService reservationService,
            final RecurringReservationService recurringReservationService
    ) {
        this.reservationService = reservationService;
        this.recurringReservationService = recurringReservationService;
    }

    @Override
    public CalendarMonthDTO getMonth(final User user, final YearMonth month, final ZoneId zone,
                                     final CalendarRole role, final ReservationState state) {
        final OffsetDateTime from = month.atDay(1).atStartOfDay(zone).toOffsetDateTime();
        final OffsetDateTime to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toOffsetDateTime();

        final OffsetDateTime now = OffsetDateTime.now();
        final List<CalendarEntryDTO> entries = new ArrayList<>();
        addSingleReservations(entries, user, from, to, state, role);
        final LocalDate lastUtcDay = to.withOffsetSameInstant(ZoneOffset.UTC).toLocalDate().plusDays(1);
        addRecurringReservations(entries, user, from, to, lastUtcDay, now, role, state);

        final Map<LocalDate, List<CalendarEntryDTO>> byDay = new TreeMap<>();
        entries.stream()
                .sorted(Comparator.comparing(CalendarEntryDTO::getStart))
                .forEach(entry -> byDay
                        .computeIfAbsent(entry.getStart().atZoneSameInstant(zone).toLocalDate(), d -> new ArrayList<>())
                        .add(entry));

        final Map<Long, List<Reservation>> conflicts = role == CalendarRole.STUDENT || state == ReservationState.CONFIRMED
                ? Collections.emptyMap()
                : recurringReservationService.getPendingConflictsForTutor(user, to);
        return new CalendarMonthDTO(month, byDay, conflicts);
    }

    private void addSingleReservations(final List<CalendarEntryDTO> entries, final User user,
                                    final OffsetDateTime from, final OffsetDateTime to,
                                    final ReservationState state, final CalendarRole role) {
        int page = 1;
        PageDTO<Reservation> result;
        do {
            result = reservationService.findByUserBetween(user, from, to, state, role, page, CalendarMonthDTO.CALENDAR_PAGE_SIZE);
            for (final Reservation reservation : result.getItems()) {
                entries.add(new CalendarEntryDTO(roleOf(user, reservation.getTutor().getUser()),
                        reservation.getTimeStart(), reservation.getTimeEnd(), reservation, null));
            }
            page++;
        } while (result.isHasNext() && page <= CalendarMonthDTO.MAX_CALENDAR_PAGES);
    }

    private void addRecurringReservations(final List<CalendarEntryDTO> entries, final User user,
                                          final OffsetDateTime from, final OffsetDateTime to,
                                          final LocalDate lastUtcDay, final OffsetDateTime now,
                                          final CalendarRole role, final ReservationState state) {
        int page = 1;
        PageDTO<RecurringReservation> result;
        do {
            result = recurringReservationService.findActiveByUser(
                     user, role, state, lastUtcDay, page, CalendarMonthDTO.CALENDAR_PAGE_SIZE);
            for (final RecurringReservation series : result.getItems()) {
                entries.addAll(occurrencesOf(user, series, from, to, lastUtcDay, now));
            }
            page++;
        } while (result.isHasNext());
    }

    private static CalendarRole roleOf(final User user, final User tutorUser) {
        return tutorUser.equals(user) ? CalendarRole.TUTOR : CalendarRole.STUDENT;
    }

    /** The dated classes of a weekly series starting in {@code [from, to)}; the series is stored in UTC. */
    private static List<CalendarEntryDTO> occurrencesOf(final User user, final RecurringReservation series,
                                                        final OffsetDateTime from, final OffsetDateTime to,
                                                        final LocalDate lastUtcDay, final OffsetDateTime now) {
        final WeeklyTimeRange range = series.toWeeklyTimeRange();
        final CalendarRole role = roleOf(user, series.getTutor().getUser());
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
