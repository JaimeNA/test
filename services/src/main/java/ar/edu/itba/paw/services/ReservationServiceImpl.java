package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.dto.BookingCalendarDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.dto.ReservationWithCounterpartDTO;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyGrid;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationInThePastException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideBookingWindowException;
import ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.persistence.ReservationDao;

@Service
public class ReservationServiceImpl implements ReservationService {
        
    private static final int MINUTES_PER_DAY = 24 * 60;
    
    private static final int NOTIFICATION_PAGE_SIZE = 200;
    private static final Logger LOGGER = LoggerFactory.getLogger(ReservationServiceImpl.class);

    private final ReservationDao reservationDao;
    private final UserService userService;
    private final TutorService tutorService;
    private final EmailService emailService;
    private final RecurringReservationService recurringReservationService;

    @Autowired
    public ReservationServiceImpl(
            final ReservationDao reservationDao,
            final UserService userService,
            final TutorService tutorService,
            final EmailService emailService,
            @Lazy final RecurringReservationService recurringReservationService
    ) {
        this.reservationDao = reservationDao;
        this.userService = userService;
        this.tutorService = tutorService;
        this.emailService = emailService;
        this.recurringReservationService = recurringReservationService;
    }

    /**
     * A class whose time already passed cannot be cancelled: past that point
     * there is nothing left to cancel, and letting the row disappear would
     * remove the reservation a student might still want to review from (the
     * review itself survives via class_records regardless — see recordClass).
     */
    private static void requireNotAlreadyPast(final Reservation reservation) {
        if (!reservation.getTimeEnd().isAfter(OffsetDateTime.now())) {
            throw new ReservationAlreadyPastException(reservation.getReservationId());
        }
    }

    @Transactional
    @Override
    public Reservation createReservation(
            final long tutorId,
            final long studentId,
            final Language language,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd
    ) {
        // Serialize concurrent bookings for this tutor: the overlap check and
        // the insert below must be atomic, and a row lock on the tutor is the
        // portable way to get that (no EXCLUDE constraint on the HSQLDB the
        // tests run on).
        reservationDao.lockForBooking(tutorId);

        final Tutor tutor = tutorService.getPublishedById(tutorId);

        if (tutor.getUser().getUserId() == studentId) {
            throw new ReservationSelfBookingException(tutorId);
        }

        if (timeStart.isBefore(OffsetDateTime.now())) {
            throw new ReservationInThePastException(tutorId);
        }

        // Resolve the tutor's offer for the requested language; reject it outright
        // instead of silently falling back to whichever language happens to be first.
        final TutorLanguage offer = tutor.getLanguages().stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .orElseThrow(() -> new TutorLanguageNotOfferedException(tutorId, language));

        // The whole span has to be inside the agenda the tutor published.
        // The client only paints the grid; the booked hours are decided here.
        if (!coversSpan(tutor, timeStart, timeEnd)) {
            throw new ReservationOutsideAvailabilityException(tutorId);
        }

        // Cap how many unanswered requests this student can pile up against
        // this same tutor: without this, one student could occupy the
        // tutor's whole agenda with requests that are never resolved.
        if (reservationDao.countPendingByTutorAndStudent(tutorId, studentId) >= MAX_PENDING_PER_STUDENT_TUTOR) {
            throw new ReservationTooManyPendingRequestsException(tutorId);
        }

        if (reservationDao.hasOverlappingReservation(tutorId, timeStart, timeEnd)) {
            throw new ReservationConflictException(tutorId);
        }

        final ZoneId tutorZone = tutor.getTimezone();
        final java.time.ZonedDateTime startInTutorZone = timeStart.atZoneSameInstant(tutorZone);
        final java.time.ZonedDateTime endInTutorZone = timeEnd.atZoneSameInstant(tutorZone);
        final short weekday = (short) (startInTutorZone.getDayOfWeek().getValue() - 1);
        final LocalDate dateInTutorZone = startInTutorZone.toLocalDate();
        if (recurringReservationService.hasOverlappingRecurringReservationOnDate(tutorId, dateInTutorZone, weekday,
                startInTutorZone.toLocalTime(), endInTutorZone.toLocalTime())) {
            throw new ReservationConflictException(tutorId);
        }

        // Nothing beyond the window the calendar actually shows may be
        // booked, even if it matches the weekly pattern: the agenda is
        // recurring, so a far-future date always "covers" the span above.
        if (timeStart.isAfter(OffsetDateTime.now().plusDays(MAX_BOOKING_DAYS_AHEAD))) {
            throw new ReservationOutsideBookingWindowException(tutorId);
        }

        final User student = userService.findById(studentId)
                .orElseThrow(() -> new UserNotFoundException(studentId));

        final BigDecimal price = offer.getHourlyRate();
        final String currency = offer.getCurrency();
        final Long availabilityId = null;

        // Persist the reservation, pending the tutor's decision. No email
        // goes out here: the tutor accepts or declines it from their "my
        // classes" tab, and that is what triggers the first notification.
        final Reservation reservation = reservationDao.create(
                tutorId,
                student.getUserId(),
                language,
                availabilityId,
                timeStart,
                timeEnd,
                price,
                currency
        );

        LOGGER.info("Reservation created: id={}, tutorId={}, studentId={}", reservation.getReservationId(), tutorId, student.getUserId());

        // Why the student wants this language, if they said so on their profile
        // for it specifically -- not their goal for any other language they study.
        final String goal = userService.getLanguages(studentId).stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .map(StudentLanguage::getGoal)
                .orElse(null);

        // sending it right here would still fire the mail on a rollback.
        emailService.sendReservationMadeTutorEmail(student, tutor.getUser(), reservation, goal);
        
        return reservation;
    }

    @Scheduled(fixedRate = EXPIRE_PENDING_SWEEP_FIXED_RATE_MS)
    @Transactional
    @Override
    public int expireStalePendingReservations() {
        final OffsetDateTime cutoff = OffsetDateTime.now().minusHours(PENDING_EXPIRATION_HOURS);
        final int expired = reservationDao.expireStalePendingReservations(cutoff);
        if (expired > 0) {
            LOGGER.info("Expired {} stale pending reservation(s) older than {}h", expired, PENDING_EXPIRATION_HOURS);
        }
        return expired;
    }

    @Scheduled(cron = NOTIFICATION_SCHEDULE, zone = "UTC")
    @Transactional(readOnly = true)
    @Override
    public int notifyNextDayReservations() {    
        final OffsetDateTime from = LocalDate.now(ZoneOffset.UTC).plusDays(1)
            .atStartOfDay().atOffset(ZoneOffset.UTC);
        final OffsetDateTime to = from.plusDays(1);

        int notified = 0;
        int page = 1;
        PageDTO<Reservation> result;

        do {
            result = reservationDao.findConfirmedBetween(from, to, page, NOTIFICATION_PAGE_SIZE);

            for (final Reservation reservation : result.getItems()) {

                // Get student and tutor from the database
                User student = userService.findById(reservation.getStudentId())
                    .orElseThrow(() -> new UserNotFoundException(reservation.getStudentId()));
                User tutor = userService.findById(reservation.getTutorId())
                    .orElseThrow(() -> new UserNotFoundException(reservation.getTutorId()));

                // Send a mail to each of them
                emailService.sendReminderEmail(reservation, student, tutor);
                emailService.sendReminderEmail(reservation, tutor, student);
                notified++;
            }
            page++;
        } while (result.isHasNext());

        LOGGER.info("Queued next-day reminders for {} reservations", notified);
        return notified;
    }

    @Transactional(readOnly = true)
    @Override
    public Reservation getById(final long reservationId) {
        return reservationDao.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }

    /**
     * Only the reservations that touch those seven days are fetched: the grid
     * has dates, so a class three weeks out has no business painting this
     * week's Monday busy.
     */
    @Transactional(readOnly = true)
    @Override
    public WeeklyGrid getBookedGrid(final long tutorId, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay);
        final List<Reservation> taken = reservationDao.findActiveByTutorIdBetween(
                tutorId, grid.getStart(), grid.getEnd());
        for (final Reservation reservation : taken) {
            grid.mark(reservation.getTimeStart(), reservation.getTimeEnd());
        }
        return grid;
    }

    @Transactional(readOnly = true)
    @Override
    public boolean hasOverlappingReservation(final long tutorId, final OffsetDateTime timeStart, final OffsetDateTime timeEnd) {
        return reservationDao.hasOverlappingReservation(tutorId, timeStart, timeEnd);
    }

    /**
     * getBookedGrid is called on this, so it skips the proxy: it runs inside
     * this method's own read-only transaction, which is what both reads need.
     */
    @Transactional(readOnly = true)
    @Override
    public BookingCalendarDTO getBookingCalendar(final long tutorId, final ZoneId zone) {
        final Tutor tutor = tutorService.getPublishedById(tutorId);
        final LocalDate firstDay = LocalDate.now(zone).plusDays(1);
        final WeeklyGrid singleBooked = getBookedGrid(tutorId, zone, firstDay);
        final WeeklyGrid recurringBooked = recurringReservationService.getRecurringBookedGrid(tutorId, zone, firstDay);
        final WeeklyGrid effectiveRecurringBooked = recurringReservationService.getEffectiveRecurringBookedGrid(tutorId, zone, firstDay);
        return new BookingCalendarDTO(tutor, tutor.agendaFor(zone, firstDay), singleBooked, recurringBooked, effectiveRecurringBooked);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<ReservationWithCounterpartDTO> getByStudentIdWithTutorName(final long studentId, final int page, final int pageSize) {
        final int totalItems = reservationDao.countByStudentId(studentId);
        final List<ReservationWithCounterpartDTO> items = totalItems == 0
                ? Collections.emptyList()
                : reservationDao.findByStudentIdWithTutorName(studentId, page, pageSize);
        return new PageDTO<>(items, page, pageSize, totalItems);
    }

    /** Same as {@link #getByStudentIdWithTutorName(long, int, int)}, from the tutor's side. */
    @Transactional(readOnly = true)
    @Override
    public PageDTO<ReservationWithCounterpartDTO> getByTutorIdWithStudentName(final long tutorId, final int page,
                                                                          final int pageSize,
                                                                          final ReservationState stateFilter) {
        final int totalItems = reservationDao.countByTutorId(tutorId, stateFilter);
        final List<ReservationWithCounterpartDTO> items = totalItems == 0
                ? Collections.emptyList()
                : reservationDao.findByTutorIdWithStudentName(tutorId, page, pageSize, stateFilter);
        return new PageDTO<>(items, page, pageSize, totalItems);
    }

    /**
     * Cancelling (by either party) deletes the row outright rather than
     * marking it {@code CANCELLED}: a cancelled class is not kept around, it
     * is gone. Both parties still hear about it, by email, before the row
     * disappears from their own "my classes" tab.
     */
    @Transactional
    @Override
    public Reservation cancelByTutor(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        if (reservation.getState() == ReservationState.CONFIRMED) {
            requireNotAlreadyPast(reservation);
        }
        reservationDao.delete(reservationId);
        reservationDao.deleteClassRecordIfUpcoming(reservationId, OffsetDateTime.now());
        LOGGER.info("Reservation cancelled by tutor: id={}", reservationId);

        final User student = userService.findById(reservation.getStudentId())
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
        emailService.sendReservationCancelledStudentEmail(student, tutor.getUser(), reservation);

        return reservation;
    }

    @Transactional
    @Override
    public Reservation cancelByStudent(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        if (reservation.getState() == ReservationState.CONFIRMED) {
            requireNotAlreadyPast(reservation);
        }
        reservationDao.delete(reservationId);
        reservationDao.deleteClassRecordIfUpcoming(reservationId, OffsetDateTime.now());
        LOGGER.info("Reservation cancelled by student: id={}", reservationId);

        final User student = userService.findById(reservation.getStudentId())
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
        emailService.sendReservationCancelledTutorEmail(student, tutor.getUser(), reservation);

        return reservation;
    }

    @Transactional
    @Override
    public Reservation confirmReservation(final long reservationId) {
        final Reservation reservation = getById(reservationId);

        if (reservation.getState() != ReservationState.CONFIRMED) {
            // A concurrent cancel or the stale-PENDING sweep can remove or
            // change this row between the read above and this write: a 0-row
            // update means there is nothing left to confirm, so nothing gets
            // recorded and no email goes out for it.
            if (reservationDao.confirm(reservationId) == 0) {
                throw new ReservationNotFoundException(reservationId);
            }
            reservationDao.recordClass(reservationId, reservation.getTutorId(), reservation.getStudentId(),
                    reservation.getTimeEnd());
            LOGGER.info("Reservation confirmed: id={}", reservationId);

            // Notify the student only on initial confirmation, with the
            // tutor's contact details so they can coordinate the class.
            final User student = userService.findById(reservation.getStudentId())
                    .orElseThrow(() -> new ReservationNotFoundException(reservationId));
            final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
            emailService.sendReservationConfirmedStudentEmail(student, tutor.getUser(), reservation);
        }

        return reservation;
    }

    @Transactional(readOnly = true)
    @Override
    public boolean hasCompletedClassWith(final long studentId, final long tutorId) {
        return reservationDao.hasCompletedClass(studentId, tutorId, OffsetDateTime.now());
    }

    /**
     * True when one range of the tutor's published agenda covers the whole
     * {@code [start, end)} span. The client only paints the agenda; what can be
     * booked is decided here.
     *
     * The span is an instant pair and the agenda is wall clock, so both ends are
     * read in the tutor's zone. A span is refused when it is empty or inverted,
     * when it is not aligned to the 30' grid, or when it leaves the day it starts
     * on; ending at midnight of the next day is the one exception.
     */
    private static boolean coversSpan(final Tutor tutor, final OffsetDateTime start, final OffsetDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return false;
        }
        final ZonedDateTime from = start.atZoneSameInstant(tutor.getTimezone());
        final ZonedDateTime to = end.atZoneSameInstant(tutor.getTimezone());
        if (from.getSecond() != 0 || from.getNano() != 0) {
            return false;
        }
        final int fromMinutes = minutesOfDay(from);
        final int toMinutes = spanEndMinutes(from, to);
        if (toMinutes < 0
                || fromMinutes % Tutor.SLOT_MINUTES != 0
                || toMinutes % Tutor.SLOT_MINUTES != 0) {
            return false;
        }

        final int weekday = from.getDayOfWeek().getValue() - 1;
        return tutor.getAvailability().stream().anyMatch(range ->
                range.getWeekday() == weekday
                        && minutesOf(range.getTimeStart()) <= fromMinutes
                        && toMinutes <= minutesOf(range.getTimeEnd()));
    }

    /** End of the span in minutes from the start of its day, or -1 if it spills over. */
    private static int spanEndMinutes(final ZonedDateTime start, final ZonedDateTime end) {
        if (end.getSecond() != 0 || end.getNano() != 0) {
            return -1;
        }
        if (start.toLocalDate().equals(end.toLocalDate())) {
            return minutesOfDay(end);
        }
        return end.toLocalDate().equals(start.toLocalDate().plusDays(1)) && minutesOfDay(end) == 0
                ? MINUTES_PER_DAY
                : -1;
    }

    private static int minutesOfDay(final ZonedDateTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    /** Minutes into the day; a stored end of 23:59:59 counts as 24:00. */
    private static int minutesOf(final LocalTime time) {
        return time.getSecond() > 0
                ? MINUTES_PER_DAY
                : time.getHour() * 60 + time.getMinute();
    }

    /** The tutor's published agenda, read on the wall clock of the viewer's zone. */
    private static WeeklyGrid agendaFor(final Tutor tutor, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid agenda = new WeeklyGrid(zone, firstDay);
        for (final WeeklyTimeRange range : tutor.getAvailability()) {
            agenda.mark(range, tutor.getTimezone());
        }
        return agenda;
    }
}
