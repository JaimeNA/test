package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;

/** A language certificate waiting for the admin review, with the tutor who offers it. */
public class PendingCertificateDTO {

    private final Tutor tutor;
    private final TutorLanguage language;

    public PendingCertificateDTO(final Tutor tutor, final TutorLanguage language) {
        this.tutor = tutor;
        this.language = language;
    }

    public Tutor getTutor() {
        return tutor;
    }

    public TutorLanguage getLanguage() {
        return language;
    }
}
