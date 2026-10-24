package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

import ar.edu.itba.paw.model.Language;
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
        final LocalTime slotEndTutor = endInTutorZone.toLocalTime().equals(LocalTime.MIDNIGHT)
                && endInTutorZone.toLocalDate().isAfter(startInTutorZone.toLocalDate())
                ? LocalTime.of(23, 59, 59)
                : endInTutorZone.toLocalTime();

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
        final LocalTime slotEndUtc = endInUtc.toLocalTime().equals(LocalTime.MIDNIGHT)
                && endInUtc.toLocalDate().isAfter(startInUtc.toLocalDate())
                ? LocalTime.of(23, 59, 59)
                : endInUtc.toLocalTime();

        if (recurringReservationDao.hasOverlappingReservation(tutorId, weekdayUtc, slotStartUtc, slotEndUtc)) {
            throw new ReservationConflictException(tutorId);
        }

        final BigDecimal price = offer.getHourlyRate();
        final String currency = offer.getCurrency();

        final LocalDate firstClassDateUtc = calculateNextFreeClassDate(
                tutorId, weekdayUtc, slotStartUtc, slotEndUtc, ZoneOffset.UTC);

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
    public LocalDate calculateNextFreeClassDate(
            final long tutorId,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final ZoneId zone
    ) {
        final LocalDate tomorrow = LocalDate.now(zone).plusDays(1);
        final int targetDayOfWeek = weekday + 1; // 0=Mon (1) -> 6=Sun (7)
        LocalDate candidate = tomorrow;
        while (candidate.getDayOfWeek().getValue() != targetDayOfWeek) {
            candidate = candidate.plusDays(1);
        }

        final OffsetDateTime slotStart = candidate.atTime(timeStart).atZone(zone).toOffsetDateTime();
        final OffsetDateTime slotEnd = timeEnd.getSecond() > 0
                ? candidate.plusDays(1).atStartOfDay(zone).toOffsetDateTime()
                : candidate.atTime(timeEnd).atZone(zone).toOffsetDateTime();

        final boolean hasSingleConflict = reservationService.hasOverlappingReservation(tutorId, slotStart, slotEnd);
        if (hasSingleConflict) {
            // Deferred to following week because the upcoming week is blocked by a single reservation
            return candidate.plusWeeks(1);
        }
        return candidate;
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
            if (recurringReservationDao.confirm(recurringReservationId) == 0) {
                throw new RecurringReservationNotFoundException(recurringReservationId);
            }
            LOGGER.info("Recurring reservation confirmed: id={}", recurringReservationId);

            final User student = userService.findById(r.getStudent().getUserId())
                    .orElseThrow(() -> new RecurringReservationNotFoundException(recurringReservationId));
            final Tutor tutor = tutorService.getPublishedById(r.getTutor().getId());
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
        final Tutor tutor = tutorService.getPublishedById(r.getTutor().getId());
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
        final Tutor tutor = tutorService.getPublishedById(r.getTutor().getId());
        emailService.sendReservationCancelledStudentEmail(student, tutor.getUser(), r);

        return r;
    }

    @Scheduled(cron = NOTIFICATION_SCHEDULE, zone = "UTC")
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
                emailService.sendReminderEmail(reservation, reservation.getStudent(), reservation.getTutor().getUser());
                emailService.sendReminderEmail(reservation, reservation.getTutor().getUser(), reservation.getStudent());
                notified++;
            }
            notificationService.notifyRecurringReminders(result.getItems(), tomorrow);
            page++;
        } while (result.isHasNext());

        LOGGER.info("Queued next-day reminders for {} recurring reservations", notified);
        return notified;
    }
}
