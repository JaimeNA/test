package ar.edu.itba.paw.model;

/**
 * State of a reservation, as stored verbatim in {@code reservations.state}
 * (the enum name is the column value; schema.sql has a CHECK constraint with
 * the same three values). Cancelling deletes the row instead of writing
 * CANCELLED (see ReservationServiceImpl.cancelByTutor/cancelByStudent), but
 * the value stays part of the contract: it is what the CHECK constraint
 * allows and what {@code hasOverlappingReservation}/{@code
 * findActiveByTutorIdBetween} filter out.
 */
public enum ReservationState {
    PENDING,
    CONFIRMED,
    CANCELLED
}
