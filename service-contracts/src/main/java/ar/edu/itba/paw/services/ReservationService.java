package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.BookingCalendarDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReservationSearchCriteriaDTO;
import ar.edu.itba.paw.model.dto.SlotDTO;
import ar.edu.itba.paw.model.dto.ReservationUpdateDTO;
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

    /**
     * How many PENDING requests a single student may have open against the
     * same tutor at once. Without a cap, one student could occupy the
     * tutor's whole agenda with requests that are never accepted or
     * declined (see {@link #createReservation}).
     */
    int MAX_PENDING_PER_STUDENT_TUTOR = 3;

    /** The longest range {@link #getSlots} answers, so one request cannot ask for a whole year. */
    int MAX_SLOT_RANGE_DAYS = Tutor.DAYS_PER_WEEK;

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
     * @throws ar.edu.itba.paw.model.exceptions.TutorNotFoundException if the tutor has paused their publication.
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
            User student,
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
    WeeklyGrid getBookedGrid(Tutor tutor, ZoneId zone, LocalDate firstDay);

    /**
     * The tutor page's booking grid for a requested week (normalized to Monday, clamped to the tutor's
     * allowed advance booking window; {@code null} means the first week with something bookable): the
     * tutor, their agenda and the hours already taken, read in the viewer's zone. Nothing of today is
     * offered, so no block on the page has already gone by. The tutor is the one the viewer is allowed
     * to see, with its rating (see {@link TutorService#getVisibleById}).
     */
    BookingCalendarDTO getBookingCalendar(Tutor tutor, ZoneId zone, LocalDate requestedWeek);

    /**
     * The blocks of the tutor's agenda that start in {@code [from, to)} and fall inside their
     * booking window, oldest first, each telling whether it can still be booked: what
     * {@link #createReservation} accepts is a run of available blocks. The window is read on the
     * tutor's clock, as the booking check reads it. Without {@code from} the range starts where
     * the window does; without {@code to} it lasts {@link #MAX_SLOT_RANGE_DAYS} days.
     */
    List<SlotDTO> getSlots(Tutor tutor, OffsetDateTime from, OffsetDateTime to);

    /**
     * A page of the reservations matching {@code criteria}, newest start first. Who may list what
     * (their own classes, or any for an admin) is decided before this is called.
     */
    PageDTO<Reservation> search(ReservationSearchCriteriaDTO criteria, int page, int pageSize);

    PageDTO<Reservation> getByStudent(User student, int page, int pageSize);

    /** The reservations booked with the tutor behind {@code tutorUser}; empty for a user who is not a tutor. */
    PageDTO<Reservation> getByTutor(User tutorUser, int page, int pageSize, ReservationState stateFilter);

    /**
     * A page of the active (PENDING or CONFIRMED) reservations of the tutor ending after {@code from},
     * ordered by start time then id.
     */
    PageDTO<Reservation> findActiveByTutorFrom(Tutor tutor, OffsetDateTime from, int page, int pageSize);

    /**
     * A page of the active (PENDING or CONFIRMED) reservations of the tutor touching {@code [from, to)},
     * ordered by start time then id; a {@code null} {@code to} means no upper bound.
     */
    PageDTO<Reservation> findActiveByTutorBetween(Tutor tutor, OffsetDateTime from, OffsetDateTime to,
                                                  int page, int pageSize);

    /**
     * All active (PENDING or CONFIRMED) reservations of the tutor touching {@code [from, to)},
     * ordered by start time then id.
     */
    List<Reservation> findActiveByTutorBetween(Tutor tutor, OffsetDateTime from, OffsetDateTime to);

    /**
     * A page of the PENDING or CONFIRMED reservations of the user starting in {@code [from, to)},
     * ordered by start time then id. A {@code null} {@code state} means both states; a {@code null}
     * {@code role} means the user on either side.
     */
    PageDTO<Reservation> findByUserBetween(User user, OffsetDateTime from, OffsetDateTime to,
                                           ReservationState state, CalendarRole role, int page, int pageSize);

    /**
     * All PENDING or CONFIRMED reservations of the user starting in {@code [from, to)},
     * ordered by start time then id.
     */
    List<Reservation> findByUserBetween(User user, OffsetDateTime from, OffsetDateTime to,
                                        ReservationState state, CalendarRole role);

    /** Active single reservations overlapping {@code series} on or after its first class date (resolved in DB). */
    List<Reservation> findConflictingWithSeries(RecurringReservation series);

    /** Active single reservations overlapping each PENDING recurring series of {@code tutorUser} (resolved in DB). */
    Map<Long, List<Reservation>> findPendingRecurringConflicts(User tutorUser, OffsetDateTime until);

    /**
     * Cancels (deletes) a reservation on behalf of {@code actor}: the student cancelling it, or the tutor
     * declining it (pending) or cancelling it (confirmed). The other party is notified by email.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if it does not exist.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException if a confirmed class already happened.
     */
    Reservation cancel(long reservationId, User actor);

    /**
     * Cancels (deletes) all these reservations on behalf of the tutor, as one operation: the rows go in
     * bulk, each student gets their mail and notification.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException if any confirmed class already happened.
     */
    List<Reservation> cancelAllByTutor(List<Reservation> reservations);

    /**
     * What deleting the tutor does to their classes, in the caller's transaction: the ones still to
     * happen are cancelled as {@link #cancelAllByTutor} does (each student gets their mail and
     * notification), and the rest are deleted too, since none may point to a profile that is gone.
     * A class that happened is still recorded apart, so its student can keep reviewing it.
     *
     * @return the cancelled upcoming reservations.
     */
    List<Reservation> removeAllOfTutor(Tutor tutor);

    /**
     * Applies the requested changes to a reservation atomically: confirming it
     * (which notifies the student by email, with the tutor's contact details,
     * only the first time) and/or editing the tutor's class information.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReservationNotFoundException if it does not exist, or is no
     *         longer pending when it gets confirmed (cancelled or expired meanwhile).
     * @throws ar.edu.itba.paw.model.exceptions.InvalidReservationTransitionException if the requested status
     *         is anything other than CONFIRMED.
     * @throws ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException if a pending reservation that
     *         already started is asked to be confirmed.
     */
    Reservation update(long reservationId, ReservationUpdateDTO changes);

    /** Whether the student has at least one CONFIRMED, already-ended class with this tutor. */
    boolean hasCompletedClassWith(long studentId, long tutorId);

    /**
     * Deletes every PENDING request older than {@link Reservation#PENDING_EXPIRATION_HOURS},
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
