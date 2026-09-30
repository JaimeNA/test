package ar.edu.itba.paw.webapp.form;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.Valid;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.TimeSlot;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.webapp.form.validation.NeighborhoodRequiredWhenPresencial;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhoto;

// No message="..." anywhere here: every error shows via the Spring-generated
// code (e.g. NotBlank.tutorProfileForm.name, NotNull.hourlyRate) resolved
// against messages.properties — see T5.3.
/** Creation ({@code /new-tutor}) and edition ({@code /tutor/profile/edit}) of a tutor profile: same form. */
@NeighborhoodRequiredWhenPresencial
public class TutorProfileForm {

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 8, fraction = 2)
    private BigDecimal hourlyRate;

    // Empty by default, like languages/availability: nothing pre-checked, and a
    // submission with no modality checkbox does not send the parameter, so the
    // binder keeps the default and @NotEmpty catches it.
    @NotEmpty
    private Set<Modality> modalities = EnumSet.noneOf(Modality.class);

    // Optional: a tutor may pick none. The cap is checked here and again in the
    // service (TooManyCategoriesException), which is the one that owns the rule.
    @Size(max = TutorCategory.MAX_PER_TUTOR)
    private Set<TutorCategory> categories = EnumSet.noneOf(TutorCategory.class);

    // The id of a catalog neighborhood (see NeighborhoodService). Required only
    // for in-person tutors: enforced by @NeighborhoodRequiredWhenPresencial.
    private Long neighborhoodId;

    @NotBlank
    @Size(max = 1000)
    private String presentation;

    @Valid
    @NotEmpty
    private List<TutorLanguageForm> languages = new ArrayList<>();

    @NotEmpty
    private List<TimeSlot> availability = new ArrayList<>();

    @ProfilePhoto
    private MultipartFile profilePhoto;

    /** Pre-filled with the current values of the already published profile. */
    public static TutorProfileForm of(final Tutor tutor) {
        final TutorProfileForm form = new TutorProfileForm();
        form.setHourlyRate(tutor.getHourlyRate());
        form.setModalities(new HashSet<>(tutor.getModalities()));
        form.setCategories(new HashSet<>(tutor.getCategories()));
        form.setNeighborhoodId(tutor.getNeighborhood() == null ? null : tutor.getNeighborhood().getId());
        form.setPresentation(tutor.getPresentation());
        form.setLanguages(tutor.getLanguages().stream()
                .map(TutorProfileForm::toLanguageForm)
                .collect(Collectors.toList()));
        form.setAvailability(toTimeSlots(tutor.getAvailabilityGrid()));
        return form;
    }

    private static TutorLanguageForm toLanguageForm(final TutorLanguage language) {
        final TutorLanguageForm form = new TutorLanguageForm();
        form.setLanguage(language.getLanguage());
        form.setMinLevel(language.getMinLevel());
        form.setMaxLevel(language.getMaxLevel());
        return form;
    }

    /** Inverse of {@code Tutor#getAvailabilityGrid()}: the grid back into the slots the form handles. */
    private static List<TimeSlot> toTimeSlots(final boolean[][] grid) {
        final List<TimeSlot> slots = new ArrayList<>();
        for (short day = 0; day < grid.length; day++) {
            for (short slot = 0; slot < grid[day].length; slot++) {
                if (grid[day][slot]) {
                    slots.add(new TimeSlot(day, slot));
                }
            }
        }
        return slots;
    }

    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }

    public Set<Modality> getModalities() { return modalities; }
    public void setModalities(final Set<Modality> modalities) { this.modalities = modalities; }

    public Set<TutorCategory> getCategories() { return categories; }
    public void setCategories(final Set<TutorCategory> categories) { this.categories = categories; }

    public Long getNeighborhoodId() { return neighborhoodId; }
    public void setNeighborhoodId(final Long neighborhoodId) { this.neighborhoodId = neighborhoodId; }

    public String getPresentation() { return trimmed(presentation); }
    public void setPresentation(final String presentation) { this.presentation = presentation; }

    public List<TutorLanguageForm> getLanguages() { return languages; }
    public void setLanguages(final List<TutorLanguageForm> languages) { this.languages = languages; }

    public List<TimeSlot> getAvailability() { return availability; }
    public void setAvailability(final List<TimeSlot> availability) { this.availability = availability; }

    public MultipartFile getProfilePhoto() { return profilePhoto; }
    public void setProfilePhoto(final MultipartFile profilePhoto) { this.profilePhoto = profilePhoto; }

    public TutorPublication toPublication() {
        final List<LanguageOffer> offers = languages.stream()
                .map(TutorLanguageForm::toOffer)
                .collect(Collectors.toList());

        return TutorPublication.builder()
                .presentation(getPresentation())
                .modalities(getModalities())
                .categories(getCategories())
                .neighborhoodId(getNeighborhoodId())
                .hourlyRate(getHourlyRate())
                .languages(offers)
                .availability(getAvailability())
                .profilePhoto(readPhotoBytes())
                .build();
    }

    private byte[] readPhotoBytes() {
        if (profilePhoto == null || profilePhoto.isEmpty()) {
            return null;
        }
        try {
            return profilePhoto.getBytes();
        } catch (final IOException e) {
            throw new UncheckedIOException("Could not read the uploaded profile photo", e);
        }
    }

    private static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }
}
