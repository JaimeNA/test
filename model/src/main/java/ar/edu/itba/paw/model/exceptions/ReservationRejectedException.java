package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.ReservationRejection;

/**
 * A booking request the domain refuses. It carries the tutor it targeted and a
 * typed reason as its own fields, so the web layer can send the student back to
 * the right page with the right message without parsing anything.
 */
public abstract class ReservationRejectedException extends RuntimeException {

    private final long tutorId;
    private final ReservationRejection rejection;

    protected ReservationRejectedException(
            final String message,
            final long tutorId,
            final ReservationRejection rejection
    ) {
        super(message);
        this.tutorId = tutorId;
        this.rejection = rejection;
    }

    public long getTutorId() {
        return tutorId;
    }

    public ReservationRejection getRejection() {
        return rejection;
    }
}
