package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationEmailIsTutorEmailException;
import ar.edu.itba.paw.persistence.ReservationDao;

@Service
public class ReservationServiceImpl implements ReservationService {

    // TODO: Get zone from the userDao
    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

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
            final String studentEmail,
            final String studentName,
            final Language language,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd
    ) {
        // 1. Fetch the tutor (throws TutorNotFoundException if not found or not published)
        final Tutor tutor = tutorService.getPublishedById(tutorId);

        // 2.a Check for overlapping reservations
        if (reservationDao.hasOverlappingReservation(tutorId, timeStart, timeEnd)) {
            throw new ReservationConflictException(tutorId);
        }

        // 2.b Check for tutor email being the same as the student email
        if (tutor.getUser().getEmail().equals(studentEmail)) {
            throw new ReservationEmailIsTutorEmailException(tutorId);
        }

        // 3. Find or create the student account by email
        final User student = userService.getOrCreate(studentEmail, studentName, "es");

        // 4. Determine the rate and language from the tutor's offer
        final TutorLanguage offer = tutor.getLanguages().stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .orElseGet(() -> tutor.getLanguages().isEmpty() ? null : tutor.getLanguages().get(0));

        final BigDecimal price = offer != null ? offer.getHourlyRate() : BigDecimal.ZERO;
        final String currency = offer != null ? offer.getCurrency() : "USD";
        final Long availabilityId = null;

        // 5. Persist the reservation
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

        // 6. Send notification emails
        emailService.sendTutorReservationEmail(student, tutor.getUser(), reservation);
        emailService.sendStudentReservationEmail(student, tutor.getUser(), reservation);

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

    @Transactional
    @Override
    public Reservation cancelByTutor(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        if ("cancelada".equals(reservation.getState())) {
            throw new ReservationNotFoundException(reservationId);
        }
        reservationDao.cancel(reservationId);
        LOGGER.info("Reservation cancelled by tutor: id={}", reservationId);

        // Notify the student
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
        if ("cancelada".equals(reservation.getState())) {
            throw new ReservationNotFoundException(reservationId);
        }
        reservationDao.cancel(reservationId);
        LOGGER.info("Reservation cancelled by student: id={}", reservationId);

        // Notify the tutor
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
        if ("cancelada".equals(reservation.getState())) {
            throw new ReservationNotFoundException(reservationId);
        }

        if (!"confirmada".equals(reservation.getState())) {
            reservationDao.confirm(reservationId);
            LOGGER.info("Reservation confirmed: id={}", reservationId);

            // Notify the student only on initial confirmation
            final User student = userService.findById(reservation.getStudentId())
                    .orElseThrow(() -> new ReservationNotFoundException(reservationId));
            final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
            emailService.sendReservationConfirmedStudentEmail(student, tutor.getUser(), reservation);
        }

        return reservation;
    }

    /**
     * Transforma las reservas activas en una grilla semanal {@code [dia][bloque]}
     * de 30 minutos para marcar horarios ocupados en la vista.
     */
    private static boolean[][] buildBookedGrid(final List<Reservation> reservations) {
        final int days = 7;
        final int slotsPerDay = 48;
        final int slotMinutes = 30;
        final boolean[][] grid = new boolean[days][slotsPerDay];
        final ZoneId zone = ZONE;
        for (final Reservation r : reservations) {
            if (r.getTimeStart() == null || r.getTimeEnd() == null) {
                continue;
            }
            final LocalDateTime localStart = r.getTimeStart().atZoneSameInstant(zone).toLocalDateTime();
            final LocalDateTime localEnd = r.getTimeEnd().atZoneSameInstant(zone).toLocalDateTime();
            final int weekday = localStart.getDayOfWeek().getValue() - 1;
            final int from = (localStart.getHour() * 60 + localStart.getMinute()) / slotMinutes;
            final int to = (localEnd.getHour() * 60 + localEnd.getMinute()) / slotMinutes;
            for (int slot = from; slot < to && slot < slotsPerDay; slot++) {
                grid[weekday][slot] = true;
            }
        }
        return grid;
    }
}
