package ar.edu.itba.paw.services;

import java.time.OffsetDateTime;
import java.util.List;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;

public interface ReservationService {

    /**
     * Creates a reservation for a class with the given tutor.
     * Finds or creates the student account from their email.
     * Notifies the student and tutor by email.
     *
     * <p>The span travels as an instant pair. Which blocks of the weekly
     * agenda it lands on is read in the zone that agenda is wall clock in.</p>
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException if the tutor does not exist or is not published.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException if the span is malformed or
     *         is not fully covered by the agenda the tutor published.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationConflictException if the span overlaps an active reservation.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationEmailIsTutorEmailException if the student email is the tutor's own.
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
     * Returns a reservation by its id.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist.
     */
    Reservation getById(long reservationId);

    /**
     * Returns all reservations for a given tutor.
     */
    List<Reservation> getByTutorId(long tutorId);

    /**
     * Returns active reservations (pending or confirmed) for a given tutor.
     */
    List<Reservation> getActiveByTutorId(long tutorId);

    /**
     * Returns active reservations (pending or confirmed) in a grid 
     * for a given tutor.
     */
    boolean[][] getBookedGridByTutorId(long tutorId);

    /**
     * Returns all reservations for a given student.
     */
    List<Reservation> getByStudentId(long studentId);

    /**
     * Cancels a reservation on behalf of the tutor. Notifies the student by email.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist or is already cancelled.
     */
    Reservation cancelByTutor(long reservationId);

    /**
     * Cancels a reservation on behalf of the student. Notifies the tutor by email.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist or is already cancelled.
     */
    Reservation cancelByStudent(long reservationId);

    /**
     * Confirms a reservation. Notifies the student by email.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist or is cancelled.
     */
    Reservation confirmReservation(long reservationId);
}
