package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.WeeklyTimeRange;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumSet;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything needed to publish a tutor profile in a single operation: the
 * person's data, the languages taught, the categories, the weekly
 * availability and (optionally) the profile photo and the certificates of
 * the languages taught.
 *
 * It is the input of {@code TutorService#publish}: the web layer builds one
 * from the form and the service splits it among user, profile, languages,
 * categories, availability and image inside a single transaction.
 */
public class TutorPublicationDTO {

    private final String presentation;
    private final Set<Modality> modalities;
    private final Set<TutorCategory> categories;
    private final Long neighborhoodId;
    private final BigDecimal hourlyRate;
    private final int minAdvanceDays;
    private final int maxAdvanceDays;
    private final List<LanguageOffer> languages;
    private final List<WeeklyTimeRange> availability;
    private final FileContentDTO profilePhoto;
    private final Map<Language, FileContentDTO> certificates;
    private final Set<Language> removedCertificates;

    private TutorPublicationDTO(final Builder builder) {
        this.presentation = builder.presentation;
        this.modalities = Collections.unmodifiableSet(builder.modalities);
        this.categories = Collections.unmodifiableSet(builder.categories);
        this.neighborhoodId = builder.neighborhoodId;
        this.hourlyRate = builder.hourlyRate;
        this.minAdvanceDays = builder.minAdvanceDays;
        this.maxAdvanceDays = builder.maxAdvanceDays;
        this.languages = Collections.unmodifiableList(builder.languages);
        this.availability = Collections.unmodifiableList(builder.availability);
        this.profilePhoto = builder.profilePhoto;
        this.certificates = Collections.unmodifiableMap(builder.certificates);
        this.removedCertificates = Collections.unmodifiableSet(builder.removedCertificates);
    }

    public String getPresentation() { return presentation; }
    public Set<Modality> getModalities() { return modalities; }
    public Set<TutorCategory> getCategories() { return categories; }
    public Long getNeighborhoodId() { return neighborhoodId; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public int getMinAdvanceDays() { return minAdvanceDays; }
    public int getMaxAdvanceDays() { return maxAdvanceDays; }
    public List<LanguageOffer> getLanguages() { return languages; }
    public List<WeeklyTimeRange> getAvailability() { return availability; }
    public FileContentDTO getProfilePhoto() { return profilePhoto; }

    /** The certificates uploaded in this publication, by language; a stored one not listed here is kept. */
    public Map<Language, FileContentDTO> getCertificates() { return certificates; }

    /** The languages whose stored certificate the tutor removed. A new file for the same language wins. */
    public Set<Language> getRemovedCertificates() { return removedCertificates; }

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
        private int minAdvanceDays = 1;
        private int maxAdvanceDays = 30;
        private List<LanguageOffer> languages = Collections.emptyList();
        private List<WeeklyTimeRange> availability = Collections.emptyList();
        private FileContentDTO profilePhoto;
        private Map<Language, FileContentDTO> certificates = new EnumMap<>(Language.class);
        private Set<Language> removedCertificates = EnumSet.noneOf(Language.class);

        private Builder() { }

        public Builder presentation(final String presentation) { this.presentation = presentation; return this; }
        public Builder modalities(final Set<Modality> modalities) { this.modalities = modalities; return this; }
        public Builder categories(final Set<TutorCategory> categories) { this.categories = categories; return this; }
        public Builder neighborhoodId(final Long neighborhoodId) { this.neighborhoodId = neighborhoodId; return this; }
        public Builder hourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; return this; }
        public Builder minAdvanceDays(final int minAdvanceDays) { this.minAdvanceDays = minAdvanceDays; return this; }
        public Builder maxAdvanceDays(final int maxAdvanceDays) { this.maxAdvanceDays = maxAdvanceDays; return this; }
        public Builder languages(final List<LanguageOffer> languages) { this.languages = languages; return this; }
        public Builder availability(final List<WeeklyTimeRange> availability) { this.availability = availability; return this; }
        public Builder profilePhoto(final FileContentDTO profilePhoto) { this.profilePhoto = profilePhoto; return this; }
        public Builder certificates(final Map<Language, FileContentDTO> certificates) { this.certificates = certificates; return this; }
        public Builder removedCertificates(final Set<Language> removedCertificates) { this.removedCertificates = removedCertificates; return this; }

        public TutorPublicationDTO build() { return new TutorPublicationDTO(this); }
    }
}
