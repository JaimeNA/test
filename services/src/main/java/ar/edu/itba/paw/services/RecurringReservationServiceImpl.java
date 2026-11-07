package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.WeeklyGrid;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.RecurringReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.persistence.RecurringReservationDao;

@Service
@Transactional(readOnly = true)
public class RecurringReservationServiceImpl implements RecurringReservationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RecurringReservationServiceImpl.class);
    private static final int MAX_PENDING_PER_STUDENT_TUTOR = 3;

    private final RecurringReservationDao recurringReservationDao;
    private final TutorService tutorService;
    private final UserService userService;
    private final ReservationService reservationService;
    private final EmailService emailService;
    private final NotificationService notificationService;

    @Autowired
    public RecurringReservationServiceImpl(
            final RecurringReservationDao recurringReservationDao,
            final TutorService tutorService,
            final UserService userService,
            @Lazy final ReservationService reservationService,
            final EmailService emailService,
            final NotificationService notificationService
    ) {
        this.recurringReservationDao = recurringReservationDao;
        this.tutorService = tutorService;
        this.userService = userService;
        this.reservationService = reservationService;
        this.emailService = emailService;
        this.notificationService = notificationService;
    }

    @Override
    public List<RecurringReservation> findActiveByUser(final User user, final CalendarRole role,
                                                       final ReservationState state,
                                                       final LocalDate firstClassOnOrBefore) {
        return recurringReservationDao.findActiveByUser(user, role, state, firstClassOnOrBefore);
    }

    @Transactional
    @Override
    public RecurringReservation bookRecurringClass(
            final long tutorId,
            final long studentId,
            final Language language,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd
    ) {
        if (tutorId == studentId) {
            throw new ReservationSelfBookingException(tutorId);
        }

        final Tutor tutor = tutorService.getPublishedById(tutorId);

        final TutorLanguage offer = tutor.getLanguages().stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .orElseThrow(() -> new TutorLanguageNotOfferedException(tutorId, language));

        final ZoneId tutorZone = tutor.getTimezone();
        final ZonedDateTime startInTutorZone = timeStart.atZoneSameInstant(tutorZone);
        final ZonedDateTime endInTutorZone = timeEnd.atZoneSameInstant(tutorZone);
        final short weekdayTutor = (short) (startInTutorZone.getDayOfWeek().getValue() - 1);
        final LocalTime slotStartTutor = startInTutorZone.toLocalTime();
        final LocalTime slotEndTutor = WeeklyTimeRange.endTimeOf(startInTutorZone, endInTutorZone);

        final boolean covered = tutor.getAvailability().stream().anyMatch(rule ->
                rule.getWeekday() == weekdayTutor &&
                !slotStartTutor.isBefore(rule.getTimeStart()) &&
                !slotEndTutor.isAfter(rule.getTimeEnd()));
        if (!covered) {
            throw new ReservationOutsideAvailabilityException(tutorId);
        }

        if (recurringReservationDao.countPendingByTutorAndStudent(tutorId, studentId) >= MAX_PENDING_PER_STUDENT_TUTOR) {
            throw new ReservationTooManyPendingRequestsException(tutorId);
        }

        final ZonedDateTime startInUtc = timeStart.atZoneSameInstant(ZoneOffset.UTC);
        final ZonedDateTime endInUtc = timeEnd.atZoneSameInstant(ZoneOffset.UTC);
        final short weekdayUtc = (short) (startInUtc.getDayOfWeek().getValue() - 1);
        final LocalTime slotStartUtc = startInUtc.toLocalTime();
        final LocalTime slotEndUtc = WeeklyTimeRange.endTimeOf(startInUtc, endInUtc);

        if (recurringReservationDao.hasOverlappingReservation(tutorId, weekdayUtc, slotStartUtc, slotEndUtc)) {
            throw new ReservationConflictException(tutorId);
        }

        final BigDecimal price = offer.getHourlyRate();
        final String currency = offer.getCurrency();

        final LocalDate firstClassDateUtc = calculateFirstClassDate(weekdayUtc, tutor.getMinAdvanceDays(), ZoneOffset.UTC);

        final User student = userService.findById(studentId)
                .orElseThrow(() -> new UserNotFoundException(studentId));

        final RecurringReservation recurringReservation = recurringReservationDao.create(
                tutor, student, language, weekdayUtc, slotStartUtc, slotEndUtc, firstClassDateUtc, price, currency);

        LOGGER.info("Recurring reservation booked: id={}, tutorId={}, studentId={}, firstClassDate={}",
                recurringReservation.getRecurringReservationId(), tutorId, studentId, firstClassDateUtc);

        final String goal = userService.getLanguages(studentId).stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .map(StudentLanguage::getGoal)
                .orElse(null);

        emailService.sendReservationMadeTutorEmail(student, tutor.getUser(), recurringReservation, goal);
        notificationService.notifyReservationRequested(recurringReservation);

        return recurringReservation;
    }

    @Override
    public RecurringReservation getById(final long recurringReservationId) {
        return recurringReservationDao.findById(recurringReservationId)
                .orElseThrow(() -> new RecurringReservationNotFoundException(recurringReservationId));
    }

    @Transactional(readOnly = true)
    @Override
    public WeeklyGrid getRecurringBookedGrid(final long tutorId, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay);
        final List<RecurringReservation> active = recurringReservationDao.findActiveByTutorId(tutorId);
        for (final RecurringReservation r : active) {
            grid.mark(r.toWeeklyTimeRange(), ZoneOffset.UTC);
        }
        return grid;
    }

    @Transactional(readOnly = true)
    @Override
    public WeeklyGrid getEffectiveRecurringBookedGrid(final long tutorId, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay);
        final List<RecurringReservation> active = recurringReservationDao.findActiveByTutorId(tutorId);
        final LocalDate eve = firstDay.minusDays(1);
        final LocalDate dayAfter = firstDay.plusDays(7);
        for (final RecurringReservation r : active) {
            final WeeklyTimeRange range = r.toWeeklyTimeRange();
            final LocalDate firstClassDate = r.getFirstClassDate();
            for (LocalDate date = eve; !date.isAfter(dayAfter); date = date.plusDays(1)) {
                if (range.fallsOn(date) && !date.isBefore(firstClassDate)) {
                    grid.mark(range.startOn(date, ZoneOffset.UTC), range.endOn(date, ZoneOffset.UTC));
                }
            }
        }
        return grid;
    }

    @Override
    public boolean hasOverlappingRecurringReservation(final long tutorId, final short weekday,
                                                      final LocalTime timeStart, final LocalTime timeEnd) {
        return recurringReservationDao.hasOverlappingReservation(tutorId, weekday, timeStart, timeEnd);
    }

    @Override
    public boolean hasOverlappingRecurringReservationOnDate(final long tutorId, final LocalDate date, final short weekday,
                                                           final LocalTime timeStart, final LocalTime timeEnd) {
        return recurringReservationDao.hasOverlappingReservationOnDate(tutorId, date, weekday, timeStart, timeEnd);
    }

    @Override
    public LocalDate calculateFirstClassDate(final short weekday, final int minAdvanceDays, final ZoneId zone) {
        final LocalDate earliest = LocalDate.now(zone).plusDays(Math.max(1, minAdvanceDays));
        final int targetDayOfWeek = weekday + 1; // 0=Mon (1) -> 6=Sun (7)
        LocalDate candidate = earliest;
        while (candidate.getDayOfWeek().getValue() != targetDayOfWeek) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    @Transactional(readOnly = true)
    @Override
    public Map<Long, List<Reservation>> getPendingConflictsForTutor(final long tutorId) {
        final List<RecurringReservation> active = recurringReservationDao.findActiveByTutorId(tutorId);
        final List<RecurringReservation> pending = active.stream()
                .filter(r -> r.getState() == ReservationState.PENDING)
                .collect(Collectors.toList());
        if (pending.isEmpty()) {
            return Collections.emptyMap();
        }

        final LocalDate minFirstClassDate = pending.stream()
                .map(RecurringReservation::getFirstClassDate)
                .min(LocalDate::compareTo)
                .orElse(null);
        if (minFirstClassDate == null) {
            return Collections.emptyMap();
        }

        final OffsetDateTime from = minFirstClassDate.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        final List<Reservation> activeSingles = reservationService.findActiveByTutorFrom(tutorId, from);

        final Map<Long, List<Reservation>> conflictsByRecurringId = new HashMap<>();
        for (final RecurringReservation r : pending) {
            final List<Reservation> conflicts = findConflicts(r, activeSingles);
            if (!conflicts.isEmpty()) {
                conflictsByRecurringId.put(r.getRecurringReservationId(), conflicts);
            }
        }
        return conflictsByRecurringId;
    }

    private List<Reservation> findConflicts(final RecurringReservation r, final List<Reservation> candidateSingles) {
        final WeeklyTimeRange recurringRange = r.toWeeklyTimeRange();
        return candidateSingles.stream()
                .filter(res -> {
                    final LocalDate date = res.getTimeStart().atZoneSameInstant(ZoneOffset.UTC).toLocalDate();
                    if (date.isBefore(r.getFirstClassDate()) || !recurringRange.fallsOn(date)) {
                        return false;
                    }
                    final OffsetDateTime start = recurringRange.startOn(date, ZoneOffset.UTC);
                    final OffsetDateTime end = recurringRange.endOn(date, ZoneOffset.UTC);
                    return res.getTimeStart().isBefore(end) && res.getTimeEnd().isAfter(start);
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> getConflictingSingleReservations(final long recurringReservationId) {
        final RecurringReservation r = getById(recurringReservationId);
        return getConflictingSingleReservations(r);
    }

    private List<Reservation> getConflictingSingleReservations(final RecurringReservation r) {
        final OffsetDateTime from = r.getFirstClassDate().atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        final List<Reservation> active = reservationService.findActiveByTutorFrom(r.getTutor().getId(), from);
        return findConflicts(r, active);
    }

    @Override
    public PageDTO<RecurringReservation> getByStudentId(final long studentId,
                                                            final int page,
                                                            final int pageSize) {
        return recurringReservationDao.findByStudentId(studentId, page, pageSize);
    }

    @Override
    public PageDTO<RecurringReservation> getByTutorId(final long tutorId,
                                                            final int page,
                                                            final int pageSize) {

        return recurringReservationDao.findByTutorId(tutorId, page, pageSize);
    }

    @Transactional
    @Override
    public RecurringReservation confirmReservation(final long recurringReservationId) {
        final RecurringReservation r = getById(recurringReservationId);
        if (r.getState() != ReservationState.CONFIRMED) {
            final List<Reservation> conflicting = getConflictingSingleReservations(r);
            for (final Reservation single : conflicting) {
                LOGGER.info("Cancelling conflicting single reservation id={} for recurring reservation id={}",
                        single.getReservationId(), recurringReservationId);
                reservationService.cancelByTutor(single.getReservationId());
            }

            if (recurringReservationDao.confirm(recurringReservationId) == 0) {
                throw new RecurringReservationNotFoundException(recurringReservationId);
            }
            LOGGER.info("Recurring reservation confirmed: id={}", recurringReservationId);

            final User student = userService.findById(r.getStudent().getUserId())
                    .orElseThrow(() -> new RecurringReservationNotFoundException(recurringReservationId));
            final Tutor tutor = tutorService.getById(r.getTutor().getId());
            emailService.sendReservationConfirmedStudentEmail(student, tutor.getUser(), r);
            notificationService.notifyReservationConfirmed(r);
        }
        return getById(recurringReservationId);
    }

    @Transactional
    @Override
    public RecurringReservation cancelByStudent(final long recurringReservationId) {
        final RecurringReservation r = getById(recurringReservationId);
        notificationService.notifyReservationCancelledByStudent(r);
        recurringReservationDao.delete(recurringReservationId);
        LOGGER.info("Recurring reservation cancelled by student: id={}", recurringReservationId);

        final User student = userService.findById(r.getStudent().getUserId())
                .orElseThrow(() -> new RecurringReservationNotFoundException(recurringReservationId));
        final Tutor tutor = tutorService.getById(r.getTutor().getId());
        emailService.sendReservationCancelledTutorEmail(student, tutor.getUser(), r);

        return r;
    }

    @Transactional
    @Override
    public RecurringReservation cancelByTutor(final long recurringReservationId) {
        final RecurringReservation r = getById(recurringReservationId);
        // Before the delete: the type (declined vs cancelled) depends on the state it has now.
        notificationService.notifyReservationCancelledByTutor(r);
        recurringReservationDao.delete(recurringReservationId);
        LOGGER.info("Recurring reservation cancelled by tutor: id={}", recurringReservationId);

        final User student = userService.findById(r.getStudent().getUserId())
                .orElseThrow(() -> new RecurringReservationNotFoundException(recurringReservationId));
        final Tutor tutor = tutorService.getById(r.getTutor().getId());
        emailService.sendReservationCancelledStudentEmail(student, tutor.getUser(), r);

        return r;
    }

    @Scheduled(cron = Tutor.NOTIFICATION_SCHEDULE, zone = "UTC")
    @Transactional
    @Override
    public int notifyNextDayReservations() {    
        final LocalDate tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        final short weekday = (short) (tomorrow.getDayOfWeek().getValue() - 1);

        int notified = 0;
        int page = 1;
        PageDTO<RecurringReservation> result;

        do {
            result = recurringReservationDao.findConfirmedInWeekday(weekday, tomorrow, page,
                    NotificationService.NOTIFICATION_PAGE_SIZE);

            for (final RecurringReservation reservation : result.getItems()) {
                if (reservation.getStudent().isReminderMailsEnabled()) {
                    emailService.sendReminderEmail(reservation, reservation.getStudent(), reservation.getTutor().getUser());
                }

                if (reservation.getTutor().getUser().isReminderMailsEnabled()) {
                    emailService.sendReminderEmail(reservation, reservation.getTutor().getUser(), reservation.getStudent());
                }
                notified++;
            }
            notificationService.notifyRecurringReminders(result.getItems(), tomorrow);
            page++;
        } while (result.isHasNext());

        LOGGER.info("Queued next-day reminders for {} recurring reservations", notified);
        return notified;
    }
}
