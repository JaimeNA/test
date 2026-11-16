package ar.edu.itba.paw.model.exceptions;

/**
 * The certificate an admin reviewed is no longer the one on file for that
 * language: the tutor replaced or removed it in the meantime. Mapped to a 409.
 */
public class CertificateChangedException extends RuntimeException {

    private final long tutorLanguageId;

    public CertificateChangedException(final long tutorLanguageId) {
        super("The certificate of tutor language " + tutorLanguageId + " changed since it was reviewed.");
        this.tutorLanguageId = tutorLanguageId;
    }

    public long getTutorLanguageId() {
        return tutorLanguageId;
    }
}
