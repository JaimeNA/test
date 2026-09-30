package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import ar.edu.itba.paw.model.BookingCalendar;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.UserClasses;
import ar.edu.itba.paw.model.WeeklyGrid;

public interface ReservationService {

    /**
     * Creates a reservation for a class with the given tutor, on behalf of
     * the given student. Pending until the tutor accepts or declines it from
     * their profile page; no email goes out for this step.
     *
     * <p>The span travels as an instant pair. Which blocks of the weekly
     * agenda it lands on is read in the tutor's zone, the one that agenda is
     * wall clock in.</p>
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
     * The hours of a tutor already taken by a pending or confirmed
     * reservation, as the seven days starting on {@code firstDay} read in the
     * viewer's zone: the layer the booking grid paints as busy.
     */
    WeeklyGrid getBookedGrid(long tutorId, ZoneId zone, LocalDate firstDay);

    /**
     * The tutor page's booking grid: the tutor, their agenda and the hours
     * already taken, for the seven days starting tomorrow in the viewer's
     * zone. Nothing of today is offered, so no block on the page has already
     * gone by.
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException if the tutor does not exist or is not published.
     */
    BookingCalendar getBookingCalendar(long tutorId, ZoneId zone);

    /**
     * Returns all reservations for a given student.
     */
    List<Reservation> getByStudentId(long studentId);

    /**
     * The "my classes" screen: the classes the user booked as a student (each
     * row carrying the tutor's name) and the ones booked with them as a tutor
     * (each row carrying the student's name), both paginated independently. The
     * tutor side is simply empty for someone who never published a profile.
     */
    UserClasses getClasses(long userId, int studentPage, int studentPageSize, int tutorPage, int tutorPageSize);

    /**
     * Cancels (deletes) a reservation on behalf of the tutor, pending or
     * confirmed. Notifies the student by email.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException if the class already happened.
     */
    Reservation cancelByTutor(long reservationId);

    /**
     * Cancels (deletes) a reservation on behalf of the student, pending or
     * confirmed. Notifies the tutor by email.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException if the class already happened.
     */
    Reservation cancelByStudent(long reservationId);

    /**
     * Confirms a pending reservation. Notifies the student by email, with the
     * tutor's contact details, only the first time it is confirmed.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if the reservation does not exist.
     */
    Reservation confirmReservation(long reservationId);

    /** Whether the student has at least one CONFIRMED, already-ended class with this tutor. */
    boolean hasCompletedClassWith(long studentId, long tutorId);
}
