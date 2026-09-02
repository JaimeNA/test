package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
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
            final String studentEmail,
            final String studentName,
            final Language language,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd
    ) {
        // 1. Obtener tutor (lanza TutorNotFoundException si no existe o no está publicado)
        final Tutor tutor = tutorService.getPublishedById(tutorId);

        // 2. Verificar que no haya solapamiento de horario
        if (reservationDao.hasOverlappingReservation(tutorId, timeStart, timeEnd)) {
            throw new ReservationConflictException(tutorId);
        }

        // 3. Buscar o crear el estudiante por su email
        final User student = userService.getOrCreate(studentEmail, studentName, "es");

        // 4. Determinar la tarifa e idioma de la oferta del tutor
        final TutorLanguage offer = tutor.getLanguages().stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .orElseGet(() -> tutor.getLanguages().isEmpty() ? null : tutor.getLanguages().get(0));

        final BigDecimal price = offer != null ? offer.getHourlyRate() : BigDecimal.ZERO;
        final String currency = offer != null ? offer.getCurrency() : "USD";
        final Long availabilityId = null;

        // 5. Persistir la reserva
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

        // 6. Notificar por correo
        emailService.sendTutorReservationEmail(student, tutor.getUser(), reservation);
        emailService.sendStudentReservationEmail(student, tutor.getUser(), reservation);

        LOGGER.info("Reserva creada: id={}, tutorId={}, studentId={}", reservation.getReservationId(), tutorId, student.getUserId());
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
    public List<Reservation> getByStudentId(final long studentId) {
        return reservationDao.findByStudentId(studentId);
    }

    @Transactional
    @Override
    public void cancelReservation(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        reservationDao.cancel(reservation.getReservationId());
        LOGGER.info("Reserva cancelada: id={}", reservationId);
    }
}
