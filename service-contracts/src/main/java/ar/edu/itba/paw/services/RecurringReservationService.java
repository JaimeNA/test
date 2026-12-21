package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.RecurringReservationSearchCriteriaDTO;
import ar.edu.itba.paw.model.dto.ReservationUpdateDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.WeeklyGrid;

public interface RecurringReservationService {

    /**
     * Books a weekly recurring class for a student with a tutor.
     * Evaluates availability against the tutor's weekly recurring calendar.
     */
    RecurringReservation bookRecurringClass(
            long tutorId,
            User student,
            Language language,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd
    );

    RecurringReservation getById(long recurringReservationId);

    /**
     * A page of the weekly classes matching {@code criteria}, the latest first class first. Who may
     * list what (their own classes, or any for an admin) is decided before this is called.
     */
    PageDTO<RecurringReservation> search(RecurringReservationSearchCriteriaDTO criteria, int page, int pageSize);

    /** The active recurring reservations of a tutor projected onto the seven days starting on firstDay. */
    WeeklyGrid getRecurringBookedGrid(Tutor tutor, ZoneId zone, LocalDate firstDay);

    /** The active recurring reservations of a tutor projected onto the seven days starting on firstDay, on or after their first class date. */
    WeeklyGrid getEffectiveRecurringBookedGrid(Tutor tutor, ZoneId zone, LocalDate firstDay);

    /** Whether an active recurring reservation overlaps with the slot on or after its first class date. */
    boolean hasOverlappingRecurringReservationOnDate(Tutor tutor, LocalDate date, short weekday, LocalTime timeStart, LocalTime timeEnd);

    /**
     * Calculates the first upcoming date when the recurring class can take place,
     * which is the first occurrence of that weekday on or after the tutor's minimum advance notice.
     */
    LocalDate calculateFirstClassDate(short weekday, int minAdvanceDays, ZoneId zone);

    /**
     * Finds active single reservations that conflict with this recurring reservation
     * on or after its first class date.
     */
    List<Reservation> getConflictingSingleReservations(RecurringReservation recurringReservation);

    /**
     * Finds active single reservations that conflict with any of the pending recurring reservations of the
     * tutor behind {@code tutorUser}, keyed by recurringReservationId. Recurring reservations without conflicts
     * are omitted from the map. A non-null {@code until} keeps only the singles starting before it (and the
     * series that can reach them); null means no bound.
     */
    Map<Long, List<Reservation>> getPendingConflictsForTutor(User tutorUser, OffsetDateTime until);

    /**
     * A page of the PENDING or CONFIRMED recurring reservations of the user whose first class is on or before
     * the given date. A null role means either side; a non-null state narrows further.
     */
    PageDTO<RecurringReservation> findActiveByUser(User user, CalendarRole role, ReservationState state,
                                                   LocalDate firstClassOnOrBefore, int page, int pageSize);

    /**
     * All PENDING or CONFIRMED recurring reservations of the user whose first class is on or before
     * the given date. A null role means either side; a non-null state narrows further.
     */
    List<RecurringReservation> findActiveByUser(User user, CalendarRole role, ReservationState state,
                                                LocalDate firstClassOnOrBefore);

    PageDTO<RecurringReservation> getByStudent(User student, int page, int pageSize);

    /** The series booked with the tutor behind {@code tutorUser}; empty for a user who is not a tutor. */
    PageDTO<RecurringReservation> getByTutor(User tutorUser, int page, int pageSize);

    /**
     * Applies the requested changes to a weekly class atomically: confirming it (which cancels the single
     * classes in its way and notifies the student by email, only the first time) and/or editing the tutor's
     * class information. A series has no single start, so there is no "already started" rule.
     *
     * @throws ar.edu.itba.paw.model.exceptions.RecurringReservationNotFoundException if it does not exist, or is
     *         no longer pending when it gets confirmed (cancelled or expired meanwhile).
     * @throws ar.edu.itba.paw.model.exceptions.InvalidReservationTransitionException if the requested status
     *         is anything other than CONFIRMED.
     */
    RecurringReservation update(long recurringReservationId, ReservationUpdateDTO changes);

    /**
     * Cancels (deletes) a weekly class, pending or confirmed, on behalf of {@code actor}: the student
     * cancelling it, or the tutor declining it (pending) or cancelling it (confirmed). The other party is
     * notified. A series has no single start, so there is no "already started" rule.
     *
     * @throws ar.edu.itba.paw.model.exceptions.RecurringReservationNotFoundException if it does not exist.
     */
    RecurringReservation cancel(long recurringReservationId, User actor);

    /**
     * What deleting the tutor does to their weekly classes, in the caller's transaction: every one is
     * cancelled on behalf of the tutor, as {@link #cancel} does, in one statement.
     *
     * @return the cancelled weekly classes.
     */
    List<RecurringReservation> cancelAllOfTutor(Tutor tutor);

    int notifyNextDayReservations();
}
