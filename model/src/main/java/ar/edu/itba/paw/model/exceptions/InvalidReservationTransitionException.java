package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationState;

/**
 * A state change a reservation or a recurring series does not allow: only confirming is a transition a caller can
 * ask for.
 */
public class InvalidReservationTransitionException extends RuntimeException {

    /** The id of the reservation or of the series, whichever the caller asked to change. */
    private final long id;
    private final ReservationState target;

    public InvalidReservationTransitionException(final long id, final ReservationState target) {
        super("Reservation " + id + " cannot move to " + target);
        this.id = id;
        this.target = target;
    }

    /** The id of the reservation or of the series. */
    public long getId() { return id; }
    public ReservationState getTarget() { return target; }
}
