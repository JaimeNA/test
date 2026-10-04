package ar.edu.itba.paw.model;

import java.util.Objects;

/**
 * A language the tutor offers and the range of CEFR levels they teach in it.
 * The bounds are stored in order: the lowest level is the minimum and the
 * highest the maximum, regardless of the order the tutor picked them in.
 */
public class LanguageOffer {

    private final Language language;
    private final ProficiencyLevel minLevel;
    private final ProficiencyLevel maxLevel;

    public LanguageOffer(final Language language, final ProficiencyLevel first, final ProficiencyLevel second) {
        this.language = language;
        final boolean ordered = first.compareTo(second) <= 0;
        this.minLevel = ordered ? first : second;
        this.maxLevel = ordered ? second : first;
    }

    public Language getLanguage() { return language; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public ProficiencyLevel getMaxLevel() { return maxLevel; }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof LanguageOffer)) return false;
        final LanguageOffer other = (LanguageOffer) o;
        return language == other.language && minLevel == other.minLevel && maxLevel == other.maxLevel;
    }

    @Override
    public int hashCode() {
        return Objects.hash(language, minLevel, maxLevel);
    }

    @Override
    public String toString() {
        return "LanguageOffer{" + language + " " + minLevel + "-" + maxLevel + "}";
    }
}
