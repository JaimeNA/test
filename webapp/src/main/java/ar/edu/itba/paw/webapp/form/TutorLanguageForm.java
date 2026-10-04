package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotNull;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.ProficiencyLevel;

// No message="..." here: errors show via the Spring-generated code
// (NotNull.language, NotNull.minLevel, NotNull.maxLevel) resolved against
// messages.properties — see T5.3. As a @Valid element of a List, Spring
// doesn't qualify the code by an object name, only by field.
/** A language selected at tutor sign-up, with both bounds of its level range. */
public class TutorLanguageForm {

    @NotNull
    private Language language;

    @NotNull
    private ProficiencyLevel minLevel;

    @NotNull
    private ProficiencyLevel maxLevel;

    public Language getLanguage() { return language; }
    public void setLanguage(final Language language) { this.language = language; }

    public ProficiencyLevel getMinLevel() { return minLevel; }
    public void setMinLevel(final ProficiencyLevel minLevel) { this.minLevel = minLevel; }

    public ProficiencyLevel getMaxLevel() { return maxLevel; }
    public void setMaxLevel(final ProficiencyLevel maxLevel) { this.maxLevel = maxLevel; }

    public LanguageOffer toOffer() {
        return new LanguageOffer(language, minLevel, maxLevel);
    }
}
