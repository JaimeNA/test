package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/** A tutor cannot book a class with themselves. */
public class ReservationSelfBookingException extends ReservationRejectedException {

    public ReservationSelfBookingException(final long tutorId) {
        super("Tutor " + tutorId + " cannot book a class with themselves.",
                tutorId, ReservationRejection.SELF_BOOKING);
    }
}
