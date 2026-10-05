package ar.edu.itba.paw.model.exceptions;

/** There is no published tutor profile with that id. */
public class TutorNotFoundException extends RuntimeException {

    private final long tutorId;

    public TutorNotFoundException(final long tutorId) {
        super("No existe un tutor publicado con id " + tutorId);
        this.tutorId = tutorId;
    }

    public long getTutorId() {
        return tutorId;
    }
}
