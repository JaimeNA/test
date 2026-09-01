package ar.edu.itba.paw.model.exceptions;

public class ReservationConflictException extends RuntimeException {

    private final long tutorId;

    public ReservationConflictException(final long tutorId) {
        super("El horario seleccionado para el tutor " + tutorId + " ya se encuentra reservado.");
        this.tutorId = tutorId;
    }

    public long getTutorId() {
        return tutorId;
    }
}
