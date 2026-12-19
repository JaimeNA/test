package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationState;

/** A state change a reservation does not allow: only confirming is a transition a caller can ask for. */
public class InvalidReservationTransitionException extends RuntimeException {

    private final long reservationId;
    private final ReservationState target;

    public InvalidReservationTransitionException(final long reservationId, final ReservationState target) {
        super("Reservation " + reservationId + " cannot move to " + target);
        this.reservationId = reservationId;
        this.target = target;
    }

    public long getReservationId() { return reservationId; }
    public ReservationState getTarget() { return target; }
}
