package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.Language;

/**
 * A tutor publish/edit brought a certificate for a language that the same
 * publication does not offer: a certificate always backs one of the
 * languages the tutor teaches.
 */
public class CertificateLanguageNotOfferedException extends RuntimeException {

    private final Language language;

    public CertificateLanguageNotOfferedException(final Language language) {
        super("Certificate for language " + language + ", which the publication does not offer.");
        this.language = language;
    }

    public Language getLanguage() {
        return language;
    }
}
