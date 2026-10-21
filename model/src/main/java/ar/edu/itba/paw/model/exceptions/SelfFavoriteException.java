package ar.edu.itba.paw.model.exceptions;

/** A tutor cannot mark their own profile as favorite. */
public class SelfFavoriteException extends RuntimeException {

    private final long tutorId;

    public SelfFavoriteException(final long tutorId) {
        super("Tutor " + tutorId + " cannot favorite themselves.");
        this.tutorId = tutorId;
    }

    public long getTutorId() { return tutorId; }
}
