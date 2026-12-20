package ar.edu.itba.paw.webapp.form;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.Valid;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.dto.TutorPublicationDTO;
import ar.edu.itba.paw.webapp.form.validation.ConsistentTutorForm;
import ar.edu.itba.paw.webapp.representation.ApiModality;

/**
 * The body of {@code PUT /tutors/{id}}: everything a tutor profile has except
 * its files (the photo and the certificates have their own endpoints). A
 * certificate already stored is kept while its language is still offered.
 */
@ConsistentTutorForm
public class TutorForm {

    private static final int PRESENTATION_MAX_LENGTH = 1000;
    private static final int RATE_INTEGER_DIGITS = 8;
    private static final int RATE_FRACTION_DIGITS = 2;

    @NotBlank
    @Size(max = PRESENTATION_MAX_LENGTH)
    private String presentation;

    @NotEmpty
    private List<@NotNull ApiModality> modalities = new ArrayList<>();

    @Size(max = TutorCategory.MAX_PER_TUTOR)
    private List<@NotNull TutorCategory> categories = new ArrayList<>();

    /** Required when the tutor teaches in person; ignored otherwise. */
    private Long neighborhoodId;

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = RATE_INTEGER_DIGITS, fraction = RATE_FRACTION_DIGITS)
    private BigDecimal hourlyRate;

    @NotNull
    @Min(Tutor.MIN_ADVANCE_DAYS_LOWER_LIMIT)
    @Max(Tutor.MIN_ADVANCE_DAYS_UPPER_LIMIT)
    private Integer minAdvanceDays = Tutor.DEFAULT_MIN_ADVANCE_DAYS;

    @NotNull
    @Min(Tutor.MAX_ADVANCE_DAYS_LOWER_LIMIT)
    @Max(Tutor.MAX_ADVANCE_DAYS_UPPER_LIMIT)
    private Integer maxAdvanceDays = Tutor.DEFAULT_MAX_ADVANCE_DAYS;

    @Valid
    @NotEmpty
    private List<@NotNull LanguageOfferForm> languages = new ArrayList<>();

    @Valid
    private List<@NotNull AvailabilityForm> availability = new ArrayList<>();

    public TutorForm() {
        // For MOXy.
    }

    public TutorPublicationDTO toPublication() {
        final Set<Modality> modalitySet = EnumSet.noneOf(Modality.class);
        modalities.forEach(modality -> modalitySet.add(modality.toModel()));
        final Set<TutorCategory> categorySet = EnumSet.noneOf(TutorCategory.class);
        categorySet.addAll(categories);
        return TutorPublicationDTO.builder()
                .presentation(presentation.trim())
                .modalities(modalitySet)
                .categories(categorySet)
                .neighborhoodId(neighborhoodId)
                .hourlyRate(hourlyRate)
                .minAdvanceDays(minAdvanceDays)
                .maxAdvanceDays(maxAdvanceDays)
                .languages(languages.stream().map(LanguageOfferForm::toModel).collect(Collectors.toList()))
                .availability(availability.stream().map(AvailabilityForm::toModel).collect(Collectors.toList()))
                .build();
    }

    public String getPresentation() { return presentation; }
    public void setPresentation(final String presentation) { this.presentation = presentation; }

    public List<ApiModality> getModalities() { return modalities; }
    public void setModalities(final List<ApiModality> modalities) { this.modalities = modalities; }

    public List<TutorCategory> getCategories() { return categories; }
    public void setCategories(final List<TutorCategory> categories) { this.categories = categories; }

    public Long getNeighborhoodId() { return neighborhoodId; }
    public void setNeighborhoodId(final Long neighborhoodId) { this.neighborhoodId = neighborhoodId; }

    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }

    public Integer getMinAdvanceDays() { return minAdvanceDays; }
    public void setMinAdvanceDays(final Integer minAdvanceDays) { this.minAdvanceDays = minAdvanceDays; }

    public Integer getMaxAdvanceDays() { return maxAdvanceDays; }
    public void setMaxAdvanceDays(final Integer maxAdvanceDays) { this.maxAdvanceDays = maxAdvanceDays; }

    public List<LanguageOfferForm> getLanguages() { return languages; }
    public void setLanguages(final List<LanguageOfferForm> languages) { this.languages = languages; }

    public List<AvailabilityForm> getAvailability() { return availability; }
    public void setAvailability(final List<AvailabilityForm> availability) { this.availability = availability; }
}
