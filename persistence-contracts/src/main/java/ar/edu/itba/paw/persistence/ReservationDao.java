package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReservationSearchCriteriaDTO;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;

public interface ReservationDao {

    Reservation create(
            Tutor tutor,
            User student,
            Language language,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd,
            BigDecimal price,
            String currency);

    Optional<Reservation> findById(long reservationId);


    /**
     * A page of the reservations matching {@code criteria}, newest start first (ties by id, newest
     * first), with tutor, tutor's user and student loaded. The total counts with the same filters.
     */
    PageDTO<Reservation> search(ReservationSearchCriteriaDTO criteria, int page, int pageSize);

    PageDTO<Reservation> findByStudent(User student, int page, int pageSize);

    /**
     * The reservations booked with the tutor whose user is {@code tutorUser} (a tutor's id is its user's
     * id), narrowed by {@code stateFilter} when it is not null. A user who is not a tutor has none.
     */
    PageDTO<Reservation> findByTutor(User tutorUser, int page, int pageSize, ReservationState stateFilter);

    /** Cancelling a reservation deletes it: a cancelled class is not kept around. */
    void delete(Reservation reservation);

    /** Deletes all these reservations in one statement. */
    void deleteAll(Collection<Reservation> reservations);

    /** Deletes every reservation of the tutor in one statement; returns how many. */
    int deleteAllByTutor(Tutor tutor);

    /**
     * Confirms a PENDING reservation. Guarded on {@code state = 'PENDING'} in
     * the WHERE clause, not just the id: a concurrent cancel or the stale-
     * PENDING sweep can remove or change the row between the caller's read
     * and this write, and the caller needs the real row count to tell a
     * successful confirm from a no-op on a row that no longer qualifies.
     *
     * @return how many rows were updated: 0 or 1.
     */
    int confirm(Reservation reservation);

    /**
     * Updates the tutor-editable class information (address or meeting link)
     * of a reservation.
     */
    void updateClassInfo(Reservation reservation, String classInfo);

    /**
     * A page of the pending or confirmed reservations of a tutor that touch the
     * {@code [from, to)} window: what the booking grid paints as taken for the
     * days it shows.
     */
    PageDTO<Reservation> findActiveByTutorBetween(Tutor tutor, OffsetDateTime from, OffsetDateTime to,
                                                  int page, int pageSize);

    /**
     * All active (PENDING or CONFIRMED) reservations of a tutor touching {@code [from, to)},
     * ordered by start time then id. Bounded by the date window, with no page cap.
     */
    List<Reservation> findActiveByTutorBetween(Tutor tutor, OffsetDateTime from, OffsetDateTime to);

    /**
     * A page of the active (PENDING or CONFIRMED) reservations of a tutor ending after
     * {@code from}, ordered by start time then id.
     */
    PageDTO<Reservation> findActiveByTutorFrom(Tutor tutor, OffsetDateTime from, int page, int pageSize);

    /**
     * A page of the PENDING or CONFIRMED reservations of the user starting in {@code [from, to)},
     * ordered by start time then id, with tutor, tutor's user and student loaded. A {@code null}
     * {@code state} means both states; a {@code null} {@code role} means the user on either side.
     */
    PageDTO<Reservation> findByUserBetween(User user, OffsetDateTime from, OffsetDateTime to,
                                           ReservationState state, CalendarRole role, int page, int pageSize);

    /**
     * All PENDING or CONFIRMED reservations of the user starting in {@code [from, to)},
     * ordered by start time then id, with tutor, tutor's user and student loaded.
     * Bounded by the date window, with no page cap.
     */
    List<Reservation> findByUserBetween(User user, OffsetDateTime from, OffsetDateTime to,
                                        ReservationState state, CalendarRole role);

    /**
     * Active single reservations of the series' tutor that overlap the weekly slot of {@code series}
     * on or after its {@code firstClassDate}, evaluated in UTC in the database.
     */
    List<Reservation> findConflictingWithSeries(RecurringReservation series);

    /**
     * Active single reservations overlapping each PENDING recurring series of the tutor behind
     * {@code tutorUser}, evaluated in UTC in the database and keyed by recurring reservation id.
     * Series without conflicts are omitted. A non-null {@code until} bounds single starts and
     * eligible series first class dates.
     */
    Map<Long, List<Reservation>> findPendingRecurringConflicts(User tutorUser, OffsetDateTime until);

    /**
     * The confirmed reservations of a user that is scheduled for the date,
     * with tutor, tutor's user and student loaded.
     */
    PageDTO<Reservation> findConfirmedBetween(OffsetDateTime from, OffsetDateTime to, final int page, final int pageSize);

    boolean hasOverlappingReservation(Tutor tutor, OffsetDateTime timeStart, OffsetDateTime timeEnd);

    /** How many PENDING requests this exact student has open against this exact tutor. */
    int countPendingByTutorAndStudent(Tutor tutor, User student);

    /**
     * Deletes every PENDING reservation created before {@code cutoff}: a
     * request the tutor never answered, expiring the same way a cancel does
     * (the row disappears). One bulk statement, not a
     * loop over individually-fetched rows.
     *
     * @return how many rows were deleted.
     */
    int expireStalePendingReservations(OffsetDateTime cutoff);

    /**
     * The PENDING reservations created before {@code cutoff}, with tutor, tutor's
     * user and student loaded, locked for the rest of the transaction so that the
     * set the caller reads is exactly the set {@link #expireStalePendingReservations}
     * then deletes.
     */
    List<Reservation> findStalePending(OffsetDateTime cutoff);

    /** Records that a CONFIRMED reservation's class happened, once, right when it is first confirmed. */
    void recordClass(Reservation reservation);

    /**
     * Up to {@code limit} classes that ended by {@code now} and whose student has not been
     * invited to review yet, oldest first, with tutor and student loaded and locked for the
     * rest of the transaction (so two instances never invite for the same class).
     */
    List<ClassRecord> findCompletedAwaitingReviewPrompt(OffsetDateTime now, int limit);

    /** Marks all these classes as invited to review, in one statement. */
    void markReviewPrompted(Collection<ClassRecord> records, OffsetDateTime now);

    /** No-op if the class already happened by {@code now}: cancelling something already over does not erase the record. */
    void deleteClassRecordIfUpcoming(Reservation reservation, OffsetDateTime now);

    /** {@link #deleteClassRecordIfUpcoming} for all these reservations, in one statement. */
    void deleteClassRecordsIfUpcoming(Collection<Reservation> reservations, OffsetDateTime now);

    /** Whether the student has at least one CONFIRMED class with this tutor whose time_end is at or before {@code now}. */
    boolean hasCompletedClass(long studentId, long tutorId, OffsetDateTime now);
}
