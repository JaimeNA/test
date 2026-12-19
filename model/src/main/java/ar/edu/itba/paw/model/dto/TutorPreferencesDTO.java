package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.TutorCategory;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;

/**
 * What a student would like in a tutor, as the search assistant asks it. Unlike
 * the filters of {@link TutorSearchCriteriaDTO}, none of these leave a tutor
 * out: each one met adds to the tutor's affinity when the search is sorted by
 * it. The ones left null (or empty, for collections) are not counted.
 */
public class TutorPreferencesDTO {

    public static final TutorPreferencesDTO NONE = builder().build();

    private final Set<TutorCategory> categories;
    private final ProficiencyLevel level;
    private final Modality modality;
    private final Set<TimeBand> timeBands;
    private final boolean weekend;
    private final BigDecimal maxHourlyRate;

    private TutorPreferencesDTO(final Builder b) {
        this.categories = Collections.unmodifiableSet(b.categories);
        this.level = b.level;
        this.modality = b.modality;
        this.timeBands = Collections.unmodifiableSet(b.timeBands);
        this.weekend = b.weekend;
        this.maxHourlyRate = b.maxHourlyRate;
    }

    public Set<TutorCategory> getCategories() { return categories; }
    public ProficiencyLevel getLevel() { return level; }
    public Modality getModality() { return modality; }
    public Set<TimeBand> getTimeBands() { return timeBands; }
    public boolean isWeekend() { return weekend; }
    public BigDecimal getMaxHourlyRate() { return maxHourlyRate; }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Set<TutorCategory> categories = Collections.emptySet();
        private ProficiencyLevel level;
        private Modality modality;
        private Set<TimeBand> timeBands = Collections.emptySet();
        private boolean weekend;
        private BigDecimal maxHourlyRate;

        private Builder() { }

        public Builder categories(Set<TutorCategory> categories) { this.categories = categories; return this; }
        public Builder level(ProficiencyLevel level) { this.level = level; return this; }
        public Builder modality(Modality modality) { this.modality = modality; return this; }
        public Builder timeBands(Set<TimeBand> timeBands) { this.timeBands = timeBands; return this; }
        public Builder weekend(boolean weekend) { this.weekend = weekend; return this; }
        public Builder maxHourlyRate(BigDecimal maxHourlyRate) { this.maxHourlyRate = maxHourlyRate; return this; }

        public TutorPreferencesDTO build() { return new TutorPreferencesDTO(this); }
    }
}
