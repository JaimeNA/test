package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.TimeSlot;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationWithCounterpart;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationInThePastException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.persistence.ReservationDao;

@Service
public class ReservationServiceImpl implements ReservationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReservationServiceImpl.class);

    private final ReservationDao reservationDao;
    private final UserService userService;
    private final TutorService tutorService;
    private final EmailService emailService;

    @Autowired
    public ReservationServiceImpl(
            final ReservationDao reservationDao,
            final UserService userService,
            final TutorService tutorService,
            final EmailService emailService
    ) {
        this.reservationDao = reservationDao;
        this.userService = userService;
        this.tutorService = tutorService;
        this.emailService = emailService;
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
        // 0. Serialize concurrent bookings for this tutor. The overlap check
        // (step 4) and the insert (step 7) must be atomic; a row lock on the
        // tutor is the portable way to get that (no EXCLUDE constraint on the
        // HSQLDB the tests run on).
        reservationDao.lockForBooking(tutorId);

        // 1. Fetch the tutor (throws TutorNotFoundException if not found or not published)
        final Tutor tutor = tutorService.getPublishedById(tutorId);

        // 2. A tutor cannot book a class with themselves.
        if (tutor.getUser().getUserId() == studentId) {
            throw new ReservationSelfBookingException(tutorId);
        }

        // 3. Nothing can be booked once it has already happened.
        if (timeStart.isBefore(OffsetDateTime.now())) {
            throw new ReservationInThePastException(tutorId);
        }

        // 4. Resolve the tutor's offer for the requested language; reject it outright
        // instead of silently falling back to whichever language happens to be first.
        final TutorLanguage offer = tutor.getLanguages().stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .orElseThrow(() -> new TutorLanguageNotOfferedException(tutorId, language));

        // 5. The whole span has to be inside the agenda the tutor published.
        // The client only paints the grid; the booked hours are decided here.
        if (!tutor.coversSpan(timeStart, timeEnd)) {
            throw new ReservationOutsideAvailabilityException(tutorId);
        }

        // 6. Check for overlapping reservations
        if (reservationDao.hasOverlappingReservation(tutorId, timeStart, timeEnd)) {
            throw new ReservationConflictException(tutorId);
        }

        final User student = userService.findById(studentId)
                .orElseThrow(() -> new UserNotFoundException(studentId));

        final BigDecimal price = offer.getHourlyRate();
        final String currency = offer.getCurrency();
        final Long availabilityId = null;

        // 7. Persist the reservation, pending the tutor's decision. No email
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
        return reservation;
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

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> getActiveByTutorId(final long tutorId) {
        return reservationDao.findActiveByTutorId(tutorId);
    }

    @Transactional(readOnly = true)
    @Override
    public boolean[][] getBookedGridByTutorId(long tutorId) {
        return buildBookedGrid(this.getActiveByTutorId(tutorId));
    }
    
    @Transactional(readOnly = true)
    @Override
    public List<Reservation> getByStudentId(final long studentId) {
        return reservationDao.findByStudentId(studentId);
    }

    @Transactional(readOnly = true)
    @Override
    public List<ReservationWithCounterpart> getByStudentIdWithTutorName(final long studentId) {
        return reservationDao.findByStudentIdWithTutorName(studentId, 1, 1);
    }

    @Transactional(readOnly = true)
    @Override
    public List<ReservationWithCounterpart> getByTutorIdWithStudentName(final long tutorId) {
        return reservationDao.findByTutorIdWithStudentName(tutorId, 1, 1);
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
        reservationDao.delete(reservationId);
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
        reservationDao.delete(reservationId);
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

        if (!"CONFIRMED".equals(reservation.getState())) {
            reservationDao.confirm(reservationId);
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

    /**
     * Turns the active reservations into the weekly {@code [day][block]} grid of
     * 30' blocks the view uses to paint the hours that are already taken.
     */
    private static boolean[][] buildBookedGrid(final List<Reservation> reservations) {
        final int days = TimeSlot.DAYS_PER_WEEK;
        final int slotsPerDay = TimeSlot.SLOTS_PER_DAY;
        final int slotMinutes = TimeSlot.SLOT_MINUTES;
        final boolean[][] grid = new boolean[days][slotsPerDay];
        for (final Reservation r : reservations) {
            if (r.getTimeStart() == null || r.getTimeEnd() == null) {
                continue;
            }
            final ZonedDateTime start = r.getTimeStart().atZoneSameInstant(TimeSlot.AGENDA_ZONE);
            final ZonedDateTime end = r.getTimeEnd().atZoneSameInstant(TimeSlot.AGENDA_ZONE);
            final int weekday = start.getDayOfWeek().getValue() - 1;
            final int from = (start.getHour() * 60 + start.getMinute()) / slotMinutes;
            // A class that ends at 00:00 has its end on the day after its start,
            // so read that as the end of the start day (1440') instead of 0.
            final int endMinutes = end.toLocalDate().isAfter(start.toLocalDate())
                    ? TimeSlot.MINUTES_PER_DAY
                    : end.getHour() * 60 + end.getMinute();
            final int to = endMinutes / slotMinutes;
            for (int slot = from; slot < to && slot < slotsPerDay; slot++) {
                grid[weekday][slot] = true;
            }
        }
        return grid;
    }
}
