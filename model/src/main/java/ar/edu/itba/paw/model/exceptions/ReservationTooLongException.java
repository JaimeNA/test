package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/** The requested span lasts longer than a single reservation may. */
public class ReservationTooLongException extends ReservationRejectedException {

    public ReservationTooLongException(final long tutorId) {
        super("The requested span for tutor " + tutorId + " exceeds the maximum duration.",
                tutorId, ReservationRejection.MAX_DURATION_EXCEEDED);
    }
}
