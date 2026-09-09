package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/** Another active reservation of the same tutor overlaps the requested span. */
public class ReservationConflictException extends ReservationRejectedException {

    public ReservationConflictException(final long tutorId) {
        super("The requested span for tutor " + tutorId + " is already booked.",
                tutorId, ReservationRejection.CONFLICT);
    }
}
