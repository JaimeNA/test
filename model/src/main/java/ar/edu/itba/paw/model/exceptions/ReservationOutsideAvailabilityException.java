package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/**
 * The requested span is not fully covered by the weekly agenda the tutor
 * published: it is empty, misaligned with the 30' grid, crosses midnight or
 * covers blocks the tutor never offered.
 */
public class ReservationOutsideAvailabilityException extends ReservationRejectedException {

    public ReservationOutsideAvailabilityException(final long tutorId) {
        super("The requested span is outside the agenda of tutor " + tutorId + ".",
                tutorId, ReservationRejection.OUTSIDE_AVAILABILITY);
    }
}
