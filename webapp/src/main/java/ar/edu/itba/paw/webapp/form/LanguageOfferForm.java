package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotNull;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.ProficiencyLevel;

/** One language a tutor teaches, and the range of levels, in the body of {@code PUT /tutors/{id}}. */
public class LanguageOfferForm {

    @NotNull
    private Language language;

    @NotNull
    private ProficiencyLevel minLevel;

    @NotNull
    private ProficiencyLevel maxLevel;

    public LanguageOfferForm() {
        // For MOXy.
    }

    public LanguageOffer toModel() {
        return new LanguageOffer(language, minLevel, maxLevel);
    }

    public Language getLanguage() { return language; }
    public void setLanguage(final Language language) { this.language = language; }

    public ProficiencyLevel getMinLevel() { return minLevel; }
    public void setMinLevel(final ProficiencyLevel minLevel) { this.minLevel = minLevel; }

    public ProficiencyLevel getMaxLevel() { return maxLevel; }
    public void setMaxLevel(final ProficiencyLevel maxLevel) { this.maxLevel = maxLevel; }
}
