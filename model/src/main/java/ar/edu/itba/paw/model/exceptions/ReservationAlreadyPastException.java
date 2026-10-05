package ar.edu.itba.paw.model.exceptions;

/** A cancel on a reservation whose time_end already passed: the class already happened, there is nothing left to cancel. */
public class ReservationAlreadyPastException extends RuntimeException {

    private final long reservationId;

    public ReservationAlreadyPastException(final long reservationId) {
        super("Reservation " + reservationId + " already ended");
        this.reservationId = reservationId;
    }

    public long getReservationId() { return reservationId; }
}
