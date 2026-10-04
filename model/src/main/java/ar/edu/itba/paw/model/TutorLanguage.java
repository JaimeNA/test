package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.util.Objects;

public class TutorLanguage {

    /** The only currency supported for now; tutor sign-up does not ask for it. */
    public static final String DEFAULT_CURRENCY = "ARS";

    private final long id;
    private final long tutorId;
    private final Language language;
    private final ProficiencyLevel minLevel;
    private final ProficiencyLevel maxLevel;
    private final BigDecimal hourlyRate;
    private final String currency;

    public TutorLanguage(final long id, final long tutorId, final Language language,
                         final ProficiencyLevel minLevel, final ProficiencyLevel maxLevel,
                         final BigDecimal hourlyRate, final String currency) {
        this.id = id;
        this.tutorId = tutorId;
        this.language = language;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.hourlyRate = hourlyRate;
        this.currency = currency;
    }

    public long getId() { return id; }
    public long getTutorId() { return tutorId; }
    public Language getLanguage() { return language; }
    public ProficiencyLevel getMinLevel() { return minLevel; }
    public ProficiencyLevel getMaxLevel() { return maxLevel; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public String getCurrency() { return currency; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TutorLanguage)) return false;
        return id == ((TutorLanguage) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "TutorLanguage{id=" + id + ", tutorId=" + tutorId + ", language=" + language + "}";
    }
}
