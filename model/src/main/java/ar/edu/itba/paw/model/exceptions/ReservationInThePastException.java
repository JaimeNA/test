package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/** The requested span starts before the current moment. */
public class ReservationInThePastException extends ReservationRejectedException {

    public ReservationInThePastException(final long tutorId) {
        super("The requested span for tutor " + tutorId + " starts in the past.",
                tutorId, ReservationRejection.PAST_START);
    }
}
