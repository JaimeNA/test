package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotNull;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.ProficiencyLevel;

/** Un idioma marcado en el alta, con los dos extremos del rango de niveles. */
public class TutorLanguageForm {

    @NotNull(message = "Elegí un idioma.")
    private Language language;

    @NotNull(message = "Elegí el rango de niveles que das de este idioma.")
    private ProficiencyLevel minLevel;

    @NotNull(message = "Elegí el rango de niveles que das de este idioma.")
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
