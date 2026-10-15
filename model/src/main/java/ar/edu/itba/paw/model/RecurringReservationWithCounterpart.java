package ar.edu.itba.paw.model;

/**
 * A {@link RecurringReservation} together with the name and email of the other party
 * in it: the tutor's when read from the student's side, the student's when
 * read from the tutor's side.
 */
public class RecurringReservationWithCounterpart {

    private final RecurringReservation recurringReservation;
    private final String counterpartName;
    private final String counterpartEmail;

    public RecurringReservationWithCounterpart(
            final RecurringReservation recurringReservation,
            final String counterpartName,
            final String counterpartEmail
    ) {
        this.recurringReservation = recurringReservation;
        this.counterpartName = counterpartName;
        this.counterpartEmail = counterpartEmail;
    }

    public RecurringReservation getRecurringReservation() {
        return recurringReservation;
    }

    public String getCounterpartName() {
        return counterpartName;
    }

    public String getCounterpartEmail() {
        return counterpartEmail;
    }
}
