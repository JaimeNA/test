package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;

public interface ReservationDao {

    Reservation create(
            Tutor tutor,
            User student,
            Language language,
            Long availabilityId,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd,
            BigDecimal price,
            String currency);

    Optional<Reservation> findById(long reservationId);


    PageDTO<Reservation> findByStudentId(long studentId, int page, int pageSize);
    
    PageDTO<Reservation> findByTutorId(long tutorId, int page, int pageSize,
                                                                    ReservationState stateFilter);

    /** How many reservations the student has, for {@link PageDTO}: same 2-query rule as any listing. */
    int countByStudentId(long studentId);

    /** How many reservations the tutor has, for {@link PageDTO}, under the same {@code stateFilter} as the listing. */
    int countByTutorId(long tutorId, ReservationState stateFilter);

    /** Cancelling a reservation deletes it: a cancelled class is not kept around. */
    void delete(long reservationId);

    /**
     * Confirms a PENDING reservation. Guarded on {@code state = 'PENDING'} in
     * the WHERE clause, not just the id: a concurrent cancel or the stale-
     * PENDING sweep can remove or change the row between the caller's read
     * and this write, and the caller needs the real row count to tell a
     * successful confirm from a no-op on a row that no longer qualifies.
     *
     * @return how many rows were updated: 0 or 1.
     */
    int confirm(long reservationId);

    /**
     * The pending or confirmed reservations of a tutor that touch the
     * {@code [from, to)} window: what the booking grid paints as taken for the
     * days it shows.
     */
    List<Reservation> findActiveByTutorIdBetween(long tutorId, OffsetDateTime from, OffsetDateTime to);

    /**
     * The active (PENDING or CONFIRMED) reservations of a tutor ending after
     * {@code from}, ordered by start time.
     */
    List<Reservation> findActiveByTutorIdFrom(long tutorId, OffsetDateTime from);

    /**
     * The PENDING or CONFIRMED reservations of the user starting in {@code [from, to)}, ordered by
     * start time then id, with tutor, tutor's user and student loaded. A {@code null} {@code state}
     * means both states; a {@code null} {@code role} means the user on either side.
     */
    List<Reservation> findByUserBetween(User user, OffsetDateTime from, OffsetDateTime to,
                                        ReservationState state, CalendarRole role);

    /**
     * The confirmed reservations of a user that is scheduled for the date,
     * with tutor, tutor's user and student loaded.
     */
    PageDTO<Reservation> findConfirmedBetween(OffsetDateTime from, OffsetDateTime to, final int page, final int pageSize);

    /**
     * Takes a row lock on the tutor for the rest of the current transaction, so
     * that the overlap check and the insert that follow it run without another
     * booking for the same tutor slipping in between.
     */
    void lockForBooking(long tutorId);

    boolean hasOverlappingReservation(long tutorId, OffsetDateTime timeStart, OffsetDateTime timeEnd);

    /** How many PENDING requests this exact student has open against this exact tutor. */
    int countPendingByTutorAndStudent(long tutorId, long studentId);

    /**
     * Deletes every PENDING reservation created before {@code cutoff}: a
     * request the tutor never answered, expiring the same way a cancel does
     * (the row disappears, no CANCELLED write). One bulk statement, not a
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
    void deleteClassRecordIfUpcoming(long reservationId, OffsetDateTime now);

    /** Whether the student has at least one CONFIRMED class with this tutor whose time_end is at or before {@code now}. */
    boolean hasCompletedClass(long studentId, long tutorId, OffsetDateTime now);
}
