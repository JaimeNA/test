package ar.edu.itba.paw.model;

/**
 * A {@link Reservation} together with the name of the other party in it: the
 * tutor's name when read from the student's side, the student's name when
 * read from the tutor's side. Resolved with a single JOIN in the DAO query
 * that produces it, never by looking the other user up per row.
 */
public class ReservationWithCounterpart {

    private final Reservation reservation;
    private final String counterpartName;

    public ReservationWithCounterpart(final Reservation reservation, final String counterpartName) {
        this.reservation = reservation;
        this.counterpartName = counterpartName;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public String getCounterpartName() {
        return counterpartName;
    }
}
