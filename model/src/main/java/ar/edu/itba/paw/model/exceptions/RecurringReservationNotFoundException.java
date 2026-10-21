package ar.edu.itba.paw.model.exceptions;

public class RecurringReservationNotFoundException extends RuntimeException {

    private final long recurringReservationId;

    public RecurringReservationNotFoundException(final long recurringReservationId) {
        super("No existe una reserva recurrente con id " + recurringReservationId);
        this.recurringReservationId = recurringReservationId;
    }

    public long getRecurringReservationId() {
        return recurringReservationId;
    }
}
