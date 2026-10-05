package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Everything needed to publish a tutor profile in a single operation: the
 * person's data, the languages taught, the categories, the weekly
 * availability and (optionally) the profile photo.
 *
 * It is the input of {@code TutorService#publish}: the web layer builds one
 * from the form and the service splits it among user, profile, languages,
 * categories, availability and image inside a single transaction.
 */
public class TutorPublication {

    private final String presentation;
    private final Set<Modality> modalities;
    private final Set<TutorCategory> categories;
    private final Long neighborhoodId;
    private final BigDecimal hourlyRate;
    private final List<LanguageOffer> languages;
    private final List<WeeklyTimeRange> availability;
    private final ImageContent profilePhoto;

    private TutorPublication(final Builder builder) {
        this.presentation = builder.presentation;
        this.modalities = Collections.unmodifiableSet(builder.modalities);
        this.categories = Collections.unmodifiableSet(builder.categories);
        this.neighborhoodId = builder.neighborhoodId;
        this.hourlyRate = builder.hourlyRate;
        this.languages = Collections.unmodifiableList(builder.languages);
        this.availability = Collections.unmodifiableList(builder.availability);
        this.profilePhoto = builder.profilePhoto;
    }

    public String getPresentation() { return presentation; }
    public Set<Modality> getModalities() { return modalities; }
    public Set<TutorCategory> getCategories() { return categories; }
    public Long getNeighborhoodId() { return neighborhoodId; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public List<LanguageOffer> getLanguages() { return languages; }
    public List<WeeklyTimeRange> getAvailability() { return availability; }
    public ImageContent getProfilePhoto() { return profilePhoto; }

    public boolean hasProfilePhoto() {
        return profilePhoto != null;
    }

    /** The neighborhood only matters when the tutor teaches in person. */
    public Long getEffectiveNeighborhoodId() {
        return modalities.contains(Modality.PRESENCIAL) ? neighborhoodId : null;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {

        private String presentation;
        private Set<Modality> modalities = EnumSet.of(Modality.VIRTUAL);
        private Set<TutorCategory> categories = EnumSet.noneOf(TutorCategory.class);
        private Long neighborhoodId;
        private BigDecimal hourlyRate = BigDecimal.ZERO;
        private List<LanguageOffer> languages = Collections.emptyList();
        private List<WeeklyTimeRange> availability = Collections.emptyList();
        private ImageContent profilePhoto;

        private Builder() { }

        public Builder presentation(final String presentation) { this.presentation = presentation; return this; }
        public Builder modalities(final Set<Modality> modalities) { this.modalities = modalities; return this; }
        public Builder categories(final Set<TutorCategory> categories) { this.categories = categories; return this; }
        public Builder neighborhoodId(final Long neighborhoodId) { this.neighborhoodId = neighborhoodId; return this; }
        public Builder hourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; return this; }
        public Builder languages(final List<LanguageOffer> languages) { this.languages = languages; return this; }
        public Builder availability(final List<WeeklyTimeRange> availability) { this.availability = availability; return this; }
        public Builder profilePhoto(final ImageContent profilePhoto) { this.profilePhoto = profilePhoto; return this; }

        public TutorPublication build() { return new TutorPublication(this); }
    }
}
