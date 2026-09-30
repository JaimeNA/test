package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/** The requested span starts further ahead than the booking window the calendar shows. */
public class ReservationOutsideBookingWindowException extends ReservationRejectedException {

    public ReservationOutsideBookingWindowException(final long tutorId) {
        super("The requested span for tutor " + tutorId + " starts beyond the booking window.",
                tutorId, ReservationRejection.BOOKING_WINDOW_EXCEEDED);
    }
}
