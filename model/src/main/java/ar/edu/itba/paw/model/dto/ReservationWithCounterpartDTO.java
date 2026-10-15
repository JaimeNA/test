package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.Reservation;

/**
 * A {@link Reservation} together with the name and email of the other party
 * in it: the tutor's when read from the student's side, the student's when
 * read from the tutor's side. Resolved with a single JOIN in the DAO query
 * that produces it, never by looking the other user up per row.
 */
public class ReservationWithCounterpartDTO {

    private final Reservation reservation;
    private final String counterpartName;
    private final String counterpartEmail;

    public ReservationWithCounterpartDTO(final Reservation reservation, final String counterpartName,
                                      final String counterpartEmail) {
        this.reservation = reservation;
        this.counterpartName = counterpartName;
        this.counterpartEmail = counterpartEmail;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public String getCounterpartName() {
        return counterpartName;
    }

    public String getCounterpartEmail() {
        return counterpartEmail;
    }
}
