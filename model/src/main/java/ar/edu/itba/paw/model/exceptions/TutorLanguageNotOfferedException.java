package ar.edu.itba.paw.model.exceptions;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ReservationRejection;

/** The tutor does not teach the requested language. */
public class TutorLanguageNotOfferedException extends ReservationRejectedException {

    private final Language language;

    public TutorLanguageNotOfferedException(final long tutorId, final Language language) {
        super("Tutor " + tutorId + " does not offer language " + language + ".",
                tutorId, ReservationRejection.LANGUAGE_NOT_OFFERED);
        this.language = language;
    }

    public Language getLanguage() {
        return language;
    }
}
