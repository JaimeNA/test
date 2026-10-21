package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.Language;

/**
 * The tutor has no certificate for that language: either the language has
 * none uploaded or the tutor does not teach it. Mapped to a 404.
 */
public class CertificateNotFoundException extends RuntimeException {

    private final long tutorId;
    private final Language language;

    public CertificateNotFoundException(final long tutorId, final Language language) {
        super("Tutor " + tutorId + " has no certificate for language " + language + ".");
        this.tutorId = tutorId;
        this.language = language;
    }

    public long getTutorId() {
        return tutorId;
    }

    public Language getLanguage() {
        return language;
    }
}
