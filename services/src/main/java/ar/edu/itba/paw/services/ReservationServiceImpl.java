package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.BookingCalendar;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.ReservationWithCounterpart;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.UserClasses;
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

    private static final Logger LOGGER = LoggerFactory.getLogger(ReservationServiceImpl.class);

    private final ReservationDao reservationDao;
    private final UserService userService;
    private final TutorService tutorService;
    private final EmailService emailService;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public ReservationServiceImpl(
            final ReservationDao reservationDao,
            final UserService userService,
            final TutorService tutorService,
            final EmailService emailService,
            final ApplicationEventPublisher eventPublisher
    ) {
        this.reservationDao = reservationDao;
        this.userService = userService;
        this.tutorService = tutorService;
        this.emailService = emailService;
        this.eventPublisher = eventPublisher;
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
        if (!tutor.coversSpan(timeStart, timeEnd)) {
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

        // Notify tutor, but only once this transaction actually commits (2.6):
        // sending it right here would still fire the mail on a rollback.
        eventPublisher.publishEvent(new AfterCommitMailEvent(
                () -> emailService.sendReservationMadeTutorEmail(student, tutor.getUser(), reservation, goal)));
        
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

    @Transactional(readOnly = true)
    @Override
    public Reservation getById(final long reservationId) {
        return reservationDao.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> getByTutorId(final long tutorId) {
        return reservationDao.findByTutorId(tutorId);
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

    /**
     * getBookedGrid is called on this, so it skips the proxy: it runs inside
     * this method's own read-only transaction, which is what both reads need.
     */
    @Transactional(readOnly = true)
    @Override
    public BookingCalendar getBookingCalendar(final long tutorId, final ZoneId zone) {
        final Tutor tutor = tutorService.getPublishedById(tutorId);
        final LocalDate firstDay = LocalDate.now(zone).plusDays(1);
        return new BookingCalendar(tutor, tutor.agendaFor(zone, firstDay), getBookedGrid(tutorId, zone, firstDay));
    }

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> getByStudentId(final long studentId) {
        return reservationDao.findByStudentId(studentId);
    }

    @Transactional(readOnly = true)
    @Override
    public UserClasses getClasses(final long userId, final int studentPage, final int studentPageSize,
                                  final int tutorPage, final int tutorPageSize) {
        return new UserClasses(
                getByStudentIdWithTutorName(userId, studentPage, studentPageSize),
                getByTutorIdWithStudentName(userId, tutorPage, tutorPageSize));
    }

    private Page<ReservationWithCounterpart> getByStudentIdWithTutorName(final long studentId, final int page,
                                                                         final int pageSize) {
        final int totalItems = reservationDao.countByStudentId(studentId);
        final List<ReservationWithCounterpart> items = totalItems == 0
                ? Collections.emptyList()
                : reservationDao.findByStudentIdWithTutorName(studentId, page, pageSize);
        return new Page<>(items, page, pageSize, totalItems);
    }

    /** Same as {@link #getByStudentIdWithTutorName}, from the tutor's side. */
    private Page<ReservationWithCounterpart> getByTutorIdWithStudentName(final long tutorId, final int page,
                                                                         final int pageSize) {
        final int totalItems = reservationDao.countByTutorId(tutorId);
        final List<ReservationWithCounterpart> items = totalItems == 0
                ? Collections.emptyList()
                : reservationDao.findByTutorIdWithStudentName(tutorId, page, pageSize);
        return new Page<>(items, page, pageSize, totalItems);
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
        eventPublisher.publishEvent(new AfterCommitMailEvent(
                () -> emailService.sendReservationCancelledStudentEmail(student, tutor.getUser(), reservation)));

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
        eventPublisher.publishEvent(new AfterCommitMailEvent(
                () -> emailService.sendReservationCancelledTutorEmail(student, tutor.getUser(), reservation)));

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
            eventPublisher.publishEvent(new AfterCommitMailEvent(
                    () -> emailService.sendReservationConfirmedStudentEmail(student, tutor.getUser(), reservation)));
        }

        return reservation;
    }

    @Transactional(readOnly = true)
    @Override
    public boolean hasCompletedClassWith(final long studentId, final long tutorId) {
        return reservationDao.hasCompletedClass(studentId, tutorId, OffsetDateTime.now());
    }
}
