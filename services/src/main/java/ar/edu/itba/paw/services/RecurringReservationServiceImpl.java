package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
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

import ar.edu.itba.paw.model.dto.CalendarMonthDTO;
import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationCategory;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReservationUpdateDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.WeeklyGrid;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.InvalidReservationTransitionException;
import ar.edu.itba.paw.model.exceptions.RecurringReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.ReservationTooLongException;
import ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.persistence.RecurringReservationDao;

@Service
@Transactional(readOnly = true)
public class RecurringReservationServiceImpl implements RecurringReservationService {

    private static final int MAX_SCAN_PAGES = WeeklyGrid.MAX_GRID_PAGES*5;

    private static final Logger LOGGER = LoggerFactory.getLogger(RecurringReservationServiceImpl.class);

    private final RecurringReservationDao recurringReservationDao;
    private final UserService userService;
    private final TutorService tutorService;
    private final ReservationService reservationService;
    private final EmailService emailService;
    private final NotificationService notificationService;

    @Autowired
    public RecurringReservationServiceImpl(
            final RecurringReservationDao recurringReservationDao,
            final UserService userService,
            final TutorService tutorService, 
            @Lazy final ReservationService reservationService,
            final EmailService emailService,
            final NotificationService notificationService
    ) {
        this.recurringReservationDao = recurringReservationDao;
        this.userService = userService;
        this.tutorService = tutorService;
        this.reservationService = reservationService;
        this.emailService = emailService;
        this.notificationService = notificationService;
    }

    @Override
    public PageDTO<RecurringReservation> findActiveByUser(final User user, final CalendarRole role,
                                                          final ReservationState state,
                                                          final LocalDate firstClassOnOrBefore,
                                                          final int page, final int pageSize) {
        return recurringReservationDao.findActiveByUser(user, role, state, firstClassOnOrBefore, page, pageSize);
    }

    @Transactional
    @Override
    public RecurringReservation bookRecurringClass(
            final long tutorId,
            final User student,
            final Language language,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd
    ) {

        final Tutor tutor = tutorService.getPublishedById(tutorId);

        // Serialize concurrent bookings for this tutor: the overlap check and
        // the insert below must be atomic, and a row lock on the tutor is the
        // portable way to get that (no EXCLUDE constraint on the HSQLDB the
        // tests run on).
        reservationService.lockTutorForBooking(tutor);

        if (tutor.getUser().equals(student)) {
            throw new ReservationSelfBookingException(tutor.getId());
        }
        if (!tutor.isPublished()) {
            throw new TutorNotFoundException(tutor.getId());
        }

        final TutorLanguage offer = tutor.findLanguage(language)
                .orElseThrow(() -> new TutorLanguageNotOfferedException(tutor.getId(), language));

        requireWithinAvailability(tutor, timeStart, timeEnd);

        if (recurringReservationDao.countPendingByTutorAndStudent(tutor, student) >= ReservationService.MAX_PENDING_PER_STUDENT_TUTOR) {
            throw new ReservationTooManyPendingRequestsException(tutor.getId());
        }

        final ZonedDateTime startInUtc = timeStart.atZoneSameInstant(ZoneOffset.UTC);
        final ZonedDateTime endInUtc = timeEnd.atZoneSameInstant(ZoneOffset.UTC);
        final short weekdayUtc = (short) (startInUtc.getDayOfWeek().getValue() - 1);
        final LocalTime slotStartUtc = startInUtc.toLocalTime();
        final LocalTime slotEndUtc = WeeklyTimeRange.endTimeOf(startInUtc, endInUtc);

        if (recurringReservationDao.hasOverlappingReservation(tutor, weekdayUtc, slotStartUtc, slotEndUtc)) {
            throw new ReservationConflictException(tutor.getId());
        }

        final LocalDate firstClassDateUtc = calculateFirstClassDate(weekdayUtc, tutor.getMinAdvanceDays(), ZoneOffset.UTC);

        final RecurringReservation recurringReservation = recurringReservationDao.create(tutor, student, language,
                weekdayUtc, slotStartUtc, slotEndUtc, firstClassDateUtc, offer.getHourlyRate(), offer.getCurrency());

        LOGGER.info("Recurring reservation booked: id={}, tutorId={}, studentId={}, firstClassDate={}",
                recurringReservation.getRecurringReservationId(), tutor.getId(), student.getUserId(), firstClassDateUtc);

        final String goal = userService.getLanguages(student.getUserId()).stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .map(StudentLanguage::getGoal)
                .orElse(null);

        if (tutor.getUser().wantsNotification(NotificationCategory.RESERVATIONS)) {
            emailService.sendReservationMadeTutorEmail(student, tutor.getUser(), recurringReservation, goal);
        }
        notificationService.notifyReservationRequested(recurringReservation);

        return recurringReservation;
    }

    /** The weekly slot has to be inside the agenda the tutor published, read on the tutor's wall clock. */
    private static void requireWithinAvailability(final Tutor tutor, final OffsetDateTime timeStart,
                                                  final OffsetDateTime timeEnd) {
        if (!tutor.coversSpan(timeStart, timeEnd)) {
            throw new ReservationOutsideAvailabilityException(tutor.getId());
        }
        if (Reservation.exceedsMaxDuration(timeStart, timeEnd)) {
            throw new ReservationTooLongException(tutor.getId());
        }
    }

    @Override
    public RecurringReservation getById(final long recurringReservationId) {
        return recurringReservationDao.findById(recurringReservationId)
                .orElseThrow(() -> new RecurringReservationNotFoundException(recurringReservationId));
    }

    @Transactional(readOnly = true)
    @Override
    public WeeklyGrid getRecurringBookedGrid(final Tutor tutor, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay);
        int page = 1;
        PageDTO<RecurringReservation> active;
        do {
            active = recurringReservationDao.findActiveByTutor(tutor, page, CalendarMonthDTO.CALENDAR_PAGE_SIZE);
            for (final RecurringReservation r : active.getItems()) {
                grid.mark(r.toWeeklyTimeRange(), ZoneOffset.UTC);
            }
            page++;
        } while (active.isHasNext() && page <= WeeklyGrid.MAX_GRID_PAGES);

        return grid;
    }

    @Transactional(readOnly = true)
    @Override
    public WeeklyGrid getEffectiveRecurringBookedGrid(final Tutor tutor, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay);
        final LocalDate eve = firstDay.minusDays(1);
        final LocalDate dayAfter = firstDay.plusDays(7);
        int page = 1;
        PageDTO<RecurringReservation> active;
        do {
            active = recurringReservationDao.findActiveByTutor(tutor, page, CalendarMonthDTO.CALENDAR_PAGE_SIZE);
            for (final RecurringReservation r : active.getItems()) {
                markEffectiveOccurrences(grid, r, eve, dayAfter);
            }
            page++;
        } while (active.isHasNext() && page <= WeeklyGrid.MAX_GRID_PAGES);
        return grid;
    }

    private static void markEffectiveOccurrences(final WeeklyGrid grid, final RecurringReservation r,
                                                 final LocalDate eve, final LocalDate dayAfter) {
        final WeeklyTimeRange range = r.toWeeklyTimeRange();
        final LocalDate firstClassDate = r.getFirstClassDate();
        for (LocalDate date = eve; !date.isAfter(dayAfter); date = date.plusDays(1)) {
            if (range.fallsOn(date) && !date.isBefore(firstClassDate)) {
                grid.mark(range.startOn(date, ZoneOffset.UTC), range.endOn(date, ZoneOffset.UTC));
            }
        }
    }

    @Override
    public boolean hasOverlappingRecurringReservationOnDate(final Tutor tutor, final LocalDate date, final short weekday,
                                                           final LocalTime timeStart, final LocalTime timeEnd) {
        return recurringReservationDao.hasOverlappingReservationOnDate(tutor, date, weekday, timeStart, timeEnd);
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
    public Map<Long, List<Reservation>> getPendingConflictsForTutor(final User tutorUser, final OffsetDateTime until) {
        // A series can only clash with singles from its first class on, so none that first
        // class date is past the day of `until` matters when the caller bounds the window.
        final LocalDate firstClassOnOrBefore = until == null
                ? null
                : until.withOffsetSameInstant(ZoneOffset.UTC).toLocalDate();
        final List<RecurringReservation> pending = loadPendingForTutor(tutorUser, firstClassOnOrBefore);
        if (pending.isEmpty()) {
            return Collections.emptyMap();
        }

        final LocalDate minFirstClassDate = pending.stream()
                .map(RecurringReservation::getFirstClassDate)
                .min(LocalDate::compareTo)
                .orElseThrow();
        final OffsetDateTime from = minFirstClassDate.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        final List<Reservation> activeSingles = loadActiveSinglesBetween(pending.get(0).getTutor(), from, until);

        final Map<Long, List<Reservation>> conflictsByRecurringId = new HashMap<>();
        for (final RecurringReservation r : pending) {
            final List<Reservation> conflicts = findConflicts(r, activeSingles);
            if (!conflicts.isEmpty()) {
                conflictsByRecurringId.put(r.getRecurringReservationId(), conflicts);
            }
        }
        return conflictsByRecurringId;
    }

    private List<RecurringReservation> loadPendingForTutor(final User tutorUser,
                                                           final LocalDate firstClassOnOrBefore) {
        final List<RecurringReservation> pending = new ArrayList<>();
        int page = 1;
        PageDTO<RecurringReservation> result;
        do {
            result = recurringReservationDao.findActiveByUser(
                    tutorUser, CalendarRole.TUTOR, ReservationState.PENDING,
                    firstClassOnOrBefore, page, CalendarMonthDTO.CALENDAR_PAGE_SIZE);
            pending.addAll(result.getItems());
            page++;
        } while (result.isHasNext() && page <= MAX_SCAN_PAGES);
        return pending;
    }

    private List<Reservation> loadActiveSinglesBetween(final Tutor tutor, final OffsetDateTime from,
                                                       final OffsetDateTime to) {
        final List<Reservation> singles = new ArrayList<>();
        int page = 1;
        PageDTO<Reservation> result;
        do {
            result = reservationService.findActiveByTutorBetween(
                    tutor, from, to, page, CalendarMonthDTO.CALENDAR_PAGE_SIZE);
            singles.addAll(result.getItems());
            page++;
        } while (result.isHasNext() && page <= MAX_SCAN_PAGES);
        return singles;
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
    public List<Reservation> getConflictingSingleReservations(final RecurringReservation r) {
        final OffsetDateTime from = r.getFirstClassDate().atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        final List<Reservation> conflicts = new ArrayList<>();
        int page = 1;
        PageDTO<Reservation> active;
        do {
            active = reservationService.findActiveByTutorFrom(
                    r.getTutor(), from, page, CalendarMonthDTO.CALENDAR_PAGE_SIZE);
            conflicts.addAll(findConflicts(r, active.getItems()));
            page++;
        } while (active.isHasNext() && page <= MAX_SCAN_PAGES);
        return conflicts;
    }

    @Override
    public PageDTO<RecurringReservation> getByStudent(final User student, final int page, final int pageSize) {
        return recurringReservationDao.findByStudent(student, page, pageSize);
    }

    @Override
    public PageDTO<RecurringReservation> getByTutor(final User tutorUser, final int page, final int pageSize) {
        return recurringReservationDao.findByTutor(tutorUser, page, pageSize);
    }

    @Transactional
    @Override
    public RecurringReservation update(final long recurringReservationId, final ReservationUpdateDTO changes) {
        final RecurringReservation r = getById(recurringReservationId);
        if (changes.getStatus() != null) {
            if (changes.getStatus() != ReservationState.CONFIRMED) {
                throw new InvalidReservationTransitionException(recurringReservationId, changes.getStatus());
            }
            confirm(r);
        }
        if (changes.isClassInfoChanged()) {
            recurringReservationDao.updateClassInfo(r, changes.getClassInfo());
            LOGGER.info("Recurring reservation class info updated: id={}", r.getRecurringReservationId());
        }
        // Return what is stored now, not the state read before the writes.
        return getById(recurringReservationId);
    }

    private void confirm(final RecurringReservation r) {
        if (r.getState() == ReservationState.CONFIRMED) {
            return;
        }
        // The single classes in the way make room for the series.
        final List<Reservation> conflicting = getConflictingSingleReservations(r);
        if (!conflicting.isEmpty()) {
            LOGGER.info("Cancelling {} single reservation(s) conflicting with recurring reservation id={}",
                    conflicting.size(), r.getRecurringReservationId());
            reservationService.cancelAllByTutor(conflicting);
        }

        if (recurringReservationDao.confirm(r) == 0) {
            throw new RecurringReservationNotFoundException(r.getRecurringReservationId());
        }
        LOGGER.info("Recurring reservation confirmed: id={}", r.getRecurringReservationId());

        if (r.getStudent().wantsNotification(NotificationCategory.RESERVATIONS)) {
            emailService.sendReservationConfirmedStudentEmail(r.getStudent(), r.getTutor().getUser(), r);
        }
        notificationService.notifyReservationConfirmed(r);
    }

    @Transactional
    @Override
    public RecurringReservation cancel(final long recurringReservationId, final User actor) {
        final RecurringReservation r = getById(recurringReservationId);
        return actor.equals(r.getStudent()) ? cancelByStudent(r) : cancelByTutor(r);
    }

    private RecurringReservation cancelByStudent(final RecurringReservation r) {
        // Touch the lazy associations so they're loaded before the delete
        final User student = r.getStudent();
        final User tutorUser = r.getTutor().getUser();
        final RecurringReservation copy = new RecurringReservation(r);

        recurringReservationDao.delete(r);
        LOGGER.info("Recurring reservation cancelled by student: id={}", r.getRecurringReservationId());

        if (tutorUser.wantsNotification(NotificationCategory.CANCELLATIONS)) {
            notificationService.notifyReservationCancelledByStudent(copy);
            emailService.sendReservationCancelledTutorEmail(student, tutorUser, copy);
        }

        return r;
    }

    private RecurringReservation cancelByTutor(final RecurringReservation r) {
        // Before the delete: the type (declined vs cancelled) depends on the state it has now.
        notificationService.notifyReservationCancelledByTutor(r);
        recurringReservationDao.delete(r);
        LOGGER.info("Recurring reservation cancelled by tutor: id={}", r.getRecurringReservationId());

        if (r.getStudent().wantsNotification(NotificationCategory.CANCELLATIONS)) {
            emailService.sendReservationCancelledStudentEmail(r.getStudent(), r.getTutor().getUser(), r);
        }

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
                if (reservation.getStudent().wantsNotification(NotificationCategory.REMINDERS)) {
                    emailService.sendReminderEmail(reservation, reservation.getStudent(), reservation.getTutor().getUser());
                }

                if (reservation.getTutor().getUser().wantsNotification(NotificationCategory.REMINDERS)) {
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
