package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/** The student already has too many unanswered PENDING requests with this same tutor. */
public class ReservationTooManyPendingRequestsException extends ReservationRejectedException {

    public ReservationTooManyPendingRequestsException(final long tutorId) {
        super("The student already has too many pending requests with tutor " + tutorId + ".",
                tutorId, ReservationRejection.TOO_MANY_PENDING_REQUESTS);
    }
}
