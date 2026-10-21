package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;

/**
 * The answers of the search assistant. Only the language filters: a tutor
 * must teach it to be recommended at all. Every other answer is a preference
 * that adds to the tutor's affinity when met; the ones left null (or empty,
 * for collections) are not counted.
 */
public class TutorRecommendationCriteriaDTO {

    /** How many tutors the assistant recommends. */
    public static final int DEFAULT_LIMIT = 3;

    private final Language language;
    private final Set<TutorCategory> categories;
    private final ProficiencyLevel level;
    private final Modality modality;
    private final Set<TimeBand> timeBands;
    private final boolean weekend;
    private final BigDecimal maxHourlyRate;
    private final int limit;
    private final Long excludeTutorId;

    private TutorRecommendationCriteriaDTO(final Builder b) {
        this.language = b.language;
        this.categories = Collections.unmodifiableSet(b.categories);
        this.level = b.level;
        this.modality = b.modality;
        this.timeBands = Collections.unmodifiableSet(b.timeBands);
        this.weekend = b.weekend;
        this.maxHourlyRate = b.maxHourlyRate;
        this.limit = b.limit;
        this.excludeTutorId = b.excludeTutorId;
    }

    public Language getLanguage() { return language; }
    /** What the student wants the language for: a tutor meets it having any of them. */
    public Set<TutorCategory> getCategories() { return categories; }
    public ProficiencyLevel getLevel() { return level; }
    public Modality getModality() { return modality; }
    public Set<TimeBand> getTimeBands() { return timeBands; }
    public boolean isWeekend() { return weekend; }
    public BigDecimal getMaxHourlyRate() { return maxHourlyRate; }
    public int getLimit() { return limit; }
    /** The caller's own tutor id, kept out of their own recommendations; null if nobody asked, or they have no profile. */
    public Long getExcludeTutorId() { return excludeTutorId; }

    /** The language is the one required answer. */
    public static Builder builder(final Language language) {
        return new Builder(language);
    }

    public static class Builder {
        private final Language language;
        private Set<TutorCategory> categories = Collections.emptySet();
        private ProficiencyLevel level;
        private Modality modality;
        private Set<TimeBand> timeBands = Collections.emptySet();
        private boolean weekend;
        private BigDecimal maxHourlyRate;
        private int limit = DEFAULT_LIMIT;
        private Long excludeTutorId;

        private Builder(final Language language) {
            this.language = language;
        }

        public Builder categories(Set<TutorCategory> categories) { this.categories = categories; return this; }
        public Builder level(ProficiencyLevel level) { this.level = level; return this; }
        public Builder modality(Modality modality) { this.modality = modality; return this; }
        public Builder timeBands(Set<TimeBand> timeBands) { this.timeBands = timeBands; return this; }
        public Builder weekend(boolean weekend) { this.weekend = weekend; return this; }
        public Builder maxHourlyRate(BigDecimal maxHourlyRate) { this.maxHourlyRate = maxHourlyRate; return this; }
        public Builder limit(int limit) { this.limit = limit; return this; }
        public Builder excludeTutorId(Long excludeTutorId) { this.excludeTutorId = excludeTutorId; return this; }

        public TutorRecommendationCriteriaDTO build() { return new TutorRecommendationCriteriaDTO(this); }
    }
}
