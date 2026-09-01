package ar.edu.itba.paw.services;

import java.time.OffsetDateTime;
import java.util.List;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;

public interface ReservationService {

    /**
     * Crea una reserva para una clase con el tutor dado.
     * Busca o crea la cuenta del estudiante a partir de su email.
     * Verifica que no exista solapamiento con otra reserva activa.
     * Notifica por email al estudiante y al tutor.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException si el tutor no existe o no está publicado.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationConflictException si el horario se solapa con una reserva existente.
     */
    Reservation createReservation(
            long tutorId,
            String studentEmail,
            String studentName,
            Language language,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd
    );

    /**
     * Obtiene una reserva por su id.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException si la reserva no existe.
     */
    Reservation getById(long reservationId);

    /**
     * Obtiene las reservas asociadas a un tutor.
     */
    List<Reservation> getByTutorId(long tutorId);

    /**
     * Obtiene las reservas vigentes (confirmadas) de un tutor.
     */
    List<Reservation> getActiveByTutorId(long tutorId);

    /**
     * Obtiene las reservas asociadas a un estudiante.
     */
    List<Reservation> getByStudentId(long studentId);

    /**
     * Cancela una reserva.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException si la reserva no existe.
     */
    void cancelReservation(long reservationId);
}
