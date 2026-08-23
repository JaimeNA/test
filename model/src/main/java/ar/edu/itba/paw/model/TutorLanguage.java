package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.util.Objects;

public class TutorLanguage {

    private final long id;
    private final long tutorId;
    private final String languageCode;
    private final ProficiencyLevel maxLevel;
    private final BigDecimal hourlyRate;
    private final String currency;

    public TutorLanguage(long id, long tutorId, String languageCode, ProficiencyLevel maxLevel,
                          BigDecimal hourlyRate, String currency) {
        this.id = id;
        this.tutorId = tutorId;
        this.languageCode = languageCode;
        this.maxLevel = maxLevel;
        this.hourlyRate = hourlyRate;
        this.currency = currency;
    }

    public long getId() { return id; }
    public long getTutorId() { return tutorId; }
    public String getLanguageCode() { return languageCode; }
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
        return "TutorLanguage{id=" + id + ", tutorId=" + tutorId + ", languageCode='" + languageCode + "'}";
    }
}
