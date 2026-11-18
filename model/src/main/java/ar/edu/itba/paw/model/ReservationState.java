package ar.edu.itba.paw.model;

/**
 * State of a reservation, as stored verbatim in {@code reservations.state} and
 * {@code recurring_reservations.state} (the enum name is the column value;
 * schema.sql has a CHECK constraint with the same values). There is no
 * cancelled state: cancelling, declining or expiring a reservation deletes its
 * row (see ReservationServiceImpl.cancelByTutor/cancelByStudent), so every
 * stored reservation is still active.
 */
public enum ReservationState {
    PENDING,
    CONFIRMED
}
