package ar.edu.itba.paw.model.exceptions;

public class ReservationNotFoundException extends RuntimeException {

    private final long reservationId;

    public ReservationNotFoundException(final long reservationId) {
        super("No existe una reserva con id " + reservationId);
        this.reservationId = reservationId;
    }

    public long getReservationId() {
        return reservationId;
    }
}
