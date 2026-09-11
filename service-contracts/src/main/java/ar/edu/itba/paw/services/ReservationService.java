package ar.edu.itba.paw.services;

import java.time.OffsetDateTime;
import java.util.List;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationWithCounterpart;

public interface ReservationService {

    /**
     * Creates a reservation for a class with the given tutor, on behalf of
     * the given student. Pending until the tutor accepts or declines it from
     * their profile page; no email goes out for this step.
     *
     * <p>The span travels as an instant pair. Which blocks of the weekly
     * agenda it lands on is read in the zone that agenda is wall clock in.</p>
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException if the tutor does not exist or is not published.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException if the span is malformed or
     *         is not fully covered by the agenda the tutor published.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationConflictException if the span overlaps an active reservation.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException if the student is the tutor themselves.
     */
    Reservation createReservation(
            long tutorId,
            long studentId,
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

    /** The student's "my classes" tab, each row carrying the tutor's name. */
    List<ReservationWithCounterpart> getByStudentIdWithTutorName(long studentId);

    /** The tutor's "my classes" tab, each row carrying the student's name. */
    List<ReservationWithCounterpart> getByTutorIdWithStudentName(long tutorId);

    /**
     * Cancels (deletes) a reservation on behalf of the tutor, pending or
     * confirmed. Notifies the student by email.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist.
     */
    Reservation cancelByTutor(long reservationId);

    /**
     * Cancels (deletes) a reservation on behalf of the student, pending or
     * confirmed. Notifies the tutor by email.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist.
     */
    Reservation cancelByStudent(long reservationId);

    /**
     * Confirms a pending reservation. Notifies the student by email, with the
     * tutor's contact details, only the first time it is confirmed.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist.
     */
    Reservation confirmReservation(long reservationId);
}
