package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.Language;

/** The same language was listed more than once in a tutor's publication or profile edit. */
public class DuplicateTutorLanguageException extends RuntimeException {

    private final Language language;

    public DuplicateTutorLanguageException(final Language language) {
        super("Language " + language + " was listed more than once");
        this.language = language;
    }

    public Language getLanguage() {
        return language;
    }
}
