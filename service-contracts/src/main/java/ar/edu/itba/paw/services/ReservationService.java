package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.BookingCalendarDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.WeeklyGrid;

public interface ReservationService {
    /**
     * How many days ahead of now a class may start: one day (nothing of
     * today is ever offered, see {@link #getBookingCalendar}) plus the seven
     * days the booking calendar paints. Kept as one constant so the grid and
     * the server-side check it backs can never drift apart.
     */                                                 
    int MAX_BOOKING_DAYS_AHEAD = 1 + Tutor.DAYS_PER_WEEK;

    /**fds
     * How many PENDING requests a single student may have open against the
     * same tutor at once. Without a cap, one student could occupy the
     * tutor's whole agenda with requests that are never accepted or
     * declined (see {@link #createReservation}).
     */
    int MAX_PENDING_PER_STUDENT_TUTOR = 3;

    /** How long an unanswered PENDING request may sit before it is auto-expired. */
    int PENDING_EXPIRATION_HOURS = Reservation.PENDING_EXPIRATION_HOURS;

    /** How often the expiration sweep runs: every hour. */
    long EXPIRE_PENDING_SWEEP_FIXED_RATE_MS = 60 * 60 * 1000L;

    /** How often the sweep that invites students to review finished classes runs: every ten minutes. */
    long REVIEW_PROMPT_SWEEP_FIXED_RATE_MS = 10 * 60 * 1000L;

    /**
     * Creates a reservation for a class with the given tutor, on behalf of
     * the given student. Pending until the tutor accepts or declines it from
     * their profile page; no email goes out for this step.
     *
     * <p>The span travels as an instant pair. Which blocks of the weekly
     * agenda it lands on is read in the tutor's zone, the one that agenda is
     * wall clock in.</p>
     *
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException if the tutor does not exist or has paused their publication.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException if the span is malformed or
     *         is not fully covered by the agenda the tutor published.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationConflictException if the span overlaps an active reservation.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException if the student is the tutor themselves.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationOutsideBookingWindowException if the span starts more
     *         than {@link #MAX_BOOKING_DAYS_AHEAD} days from now.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException if the student
     *         already has {@link #MAX_PENDING_PER_STUDENT_TUTOR} PENDING requests with this tutor.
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
     * The hours of a tutor already taken by a pending or confirmed
     * reservation, as the seven days starting on {@code firstDay} read in the
     * viewer's zone: the layer the booking grid paints as busy.
     */
    WeeklyGrid getBookedGrid(long tutorId, ZoneId zone, LocalDate firstDay);

    /**
     * The tutor page's booking grid: the tutor, their agenda and the hours
     * already taken, for the seven days starting tomorrow in the viewer's
     * zone. Nothing of today is offered, so no block on the page has already
     * gone by. A paused tutor still sees their own page ({@code viewerId} is
     * null for a visitor).
     */
    BookingCalendarDTO getBookingCalendar(long tutorId, Long viewerId, ZoneId zone);

    /**
     * The tutor page's booking grid for a specific requested week (normalized to Monday),
     * clamped to the tutor's allowed advance booking window.
     */
    BookingCalendarDTO getBookingCalendar(long tutorId, Long viewerId, ZoneId zone, LocalDate requestedWeek);

    PageDTO<Reservation> getByStudentId(long studentId, int page, int pageSize);

    PageDTO<Reservation> getByTutorId(long tutorId, int page, int pageSize,
                                                                   ReservationState stateFilter);

    List<Reservation> findActiveByTutorFrom(long tutorId, OffsetDateTime from);

    /**
     * The PENDING or CONFIRMED reservations of the user starting in {@code [from, to)}, ordered by start.
     * A null state means both states; a null role means the user on either side.
     */
    List<Reservation> findByUserBetween(User user, OffsetDateTime from, OffsetDateTime to,
                                        ReservationState state, CalendarRole role);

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

    /**
     * Deletes every PENDING request older than {@link #PENDING_EXPIRATION_HOURS},
     * freeing the slots it held. Runs on a fixed schedule; also callable directly
     * for tests and for an on-demand admin trigger if one is ever added.
     *
     * @return how many requests were expired.
     */
    int expireStalePendingReservations();

    /**
     * Invites the students whose class already ended to review the tutor
     * (an in-app notification, once per class record, per student and tutor
     * within a sweep). Runs on a fixed schedule.
     *
     * @return how many finished classes were handled.
     */
    int notifyCompletedClasses();

    /**
     * Notifies the users that have a reserved class the next day.
     *
     * @return how many requests were notified.
     */
    int notifyNextDayReservations();
}
