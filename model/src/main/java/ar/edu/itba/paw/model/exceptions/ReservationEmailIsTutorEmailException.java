package ar.edu.itba.paw.model.exceptions;

public class ReservationEmailIsTutorEmailException extends RuntimeException {

    private final long tutorId;

    public ReservationEmailIsTutorEmailException(final long tutorId) {
        super("El mail elegido para el tutor es el mail del tutor " + tutorId);
        this.tutorId = tutorId;
    }

    public long getTutorId() {
        return tutorId;
    }
}
