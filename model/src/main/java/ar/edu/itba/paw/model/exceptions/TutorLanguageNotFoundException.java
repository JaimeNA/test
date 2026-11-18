package ar.edu.itba.paw.model.exceptions;

/** There is no neighborhood in the catalog with the given id. */
public class TutorLanguageNotFoundException extends RuntimeException {

    private final long tutorLanguageId;

    public TutorLanguageNotFoundException(final long tutorLanguageId) {
        super("Unable to find language " + tutorLanguageId + ".");
        this.tutorLanguageId = tutorLanguageId;
    }

    public long getTutorLanguageId() {
        return tutorLanguageId;
    }
}
