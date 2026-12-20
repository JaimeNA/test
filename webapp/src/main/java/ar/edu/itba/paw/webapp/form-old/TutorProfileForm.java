package ar.edu.itba.paw.webapp.form;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Collection;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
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

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.model.dto.TutorPublicationDTO;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.webapp.form.validation.AdvanceDaysRange;
import ar.edu.itba.paw.webapp.form.validation.FileFormat;
import ar.edu.itba.paw.webapp.form.validation.CertificateFile;
import ar.edu.itba.paw.webapp.form.validation.NeighborhoodRequiredWhenPresencial;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhoto;
import ar.edu.itba.paw.webapp.form.validation.AvailabilityGrid;

// No message="..." anywhere here: every error shows via the Spring-generated
// code (e.g. NotBlank.tutorProfileForm.name, NotNull.hourlyRate) resolved
// against messages.properties — see T5.3.
/** Creation ({@code /new-tutor}) and edition ({@code /tutor/profile/edit}) of a tutor profile: same form. */
@NeighborhoodRequiredWhenPresencial
@AdvanceDaysRange
public class TutorProfileForm {

    public static final int DEFAULT_MIN_ADVANCE_DAYS = Tutor.DEFAULT_MIN_ADVANCE_DAYS;
    public static final int DEFAULT_MAX_ADVANCE_DAYS = Tutor.DEFAULT_MAX_ADVANCE_DAYS;
    public static final int MAX_MIN_ADVANCE_DAYS_LIMIT = Tutor.MIN_ADVANCE_DAYS_UPPER_LIMIT;
    public static final int MAX_ADVANCE_DAYS_LIMIT = Tutor.MAX_ADVANCE_DAYS_UPPER_LIMIT;

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 8, fraction = 2)
    private BigDecimal hourlyRate;

    @NotNull
    @Min(1)
    @Max(MAX_MIN_ADVANCE_DAYS_LIMIT)
    private Integer minAdvanceDays = DEFAULT_MIN_ADVANCE_DAYS;

    @NotNull
    @Min(1)
    @Max(MAX_ADVANCE_DAYS_LIMIT)
    private Integer maxAdvanceDays = DEFAULT_MAX_ADVANCE_DAYS;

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

    // [day][block] of 30', posted by the agenda editor as availability[day][block]=true.
    @AvailabilityGrid(slotMinutes = Tutor.SLOT_MINUTES)
    private boolean[][] availability = new boolean[Tutor.DAYS_PER_WEEK][Tutor.SLOTS_PER_DAY];

    @ProfilePhoto
    private MultipartFile profilePhoto;

    // One optional file per language row, posted as certificates[EN]. Every
    // row has its input, hidden or not, so the rows the tutor deselected send
    // theirs too (empty or not): getCertificateContents leaves them out.
    private Map<Language, @CertificateFile MultipartFile> certificates = new EnumMap<>(Language.class);

    // The languages whose stored certificate the tutor removed with the X,
    // posted as removedCertificates=EN.
    private Set<Language> removedCertificates = EnumSet.noneOf(Language.class);

    /** Pre-filled with the current values of the already published profile. */
    public static TutorProfileForm of(final Tutor tutor, final List<WeeklyTimeRange> availability) {
        final TutorProfileForm form = new TutorProfileForm();
        form.setHourlyRate(tutor.getHourlyRate());
        form.setMinAdvanceDays(tutor.getMinAdvanceDays());
        form.setMaxAdvanceDays(tutor.getMaxAdvanceDays());
        form.setModalities(new HashSet<>(tutor.getModalities()));
        form.setCategories(new HashSet<>(tutor.getCategories()));
        form.setNeighborhoodId(tutor.getNeighborhood() == null ? null : tutor.getNeighborhood().getId());
        form.setPresentation(tutor.getPresentation());
        form.setLanguages(tutor.getLanguages().stream()
                .map(TutorProfileForm::toLanguageForm)
                .collect(Collectors.toList()));
        form.setAvailability(toSlotGrid(availability));
        return form;
    }

    private static TutorLanguageForm toLanguageForm(final TutorLanguage language) {
        final TutorLanguageForm form = new TutorLanguageForm();
        form.setLanguage(language.getLanguage());
        form.setMinLevel(language.getMinLevel());
        form.setMaxLevel(language.getMaxLevel());
        return form;
    }

    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }

    public Integer getMinAdvanceDays() { return minAdvanceDays; }
    public void setMinAdvanceDays(final Integer minAdvanceDays) { this.minAdvanceDays = minAdvanceDays; }

    public Integer getMaxAdvanceDays() { return maxAdvanceDays; }
    public void setMaxAdvanceDays(final Integer maxAdvanceDays) { this.maxAdvanceDays = maxAdvanceDays; }

    public Set<Modality> getModalities() { return modalities; }
    public void setModalities(final Set<Modality> modalities) { this.modalities = modalities; }

    public Set<TutorCategory> getCategories() { return categories; }
    public void setCategories(final Set<TutorCategory> categories) { this.categories = categories; }

    public Long getNeighborhoodId() { return neighborhoodId; }
    public void setNeighborhoodId(final Long neighborhoodId) { this.neighborhoodId = neighborhoodId; }

    public String getPresentation() { return FormValues.trimmed(presentation); }
    public void setPresentation(final String presentation) { this.presentation = presentation; }

    public List<TutorLanguageForm> getLanguages() { return languages; }
    public void setLanguages(final List<TutorLanguageForm> languages) { this.languages = languages; }

    public boolean[][] getAvailability() { return availability; }
    public void setAvailability(final boolean[][] availability) { this.availability = availability; }

    public MultipartFile getProfilePhoto() { return profilePhoto; }
    public void setProfilePhoto(final MultipartFile profilePhoto) { this.profilePhoto = profilePhoto; }

    public Map<Language, MultipartFile> getCertificates() { return certificates; }
    public void setCertificates(final Map<Language, MultipartFile> certificates) { this.certificates = certificates; }

    public Set<Language> getRemovedCertificates() { return removedCertificates; }
    public void setRemovedCertificates(final Set<Language> removedCertificates) {
        this.removedCertificates = removedCertificates;
    }

    /**
     * The files uploaded for the languages being offered, with the content
     * type detected from their bytes. A file chosen on a row the tutor then
     * deselected is left out: the row is only hidden, so its input still posts.
     */
    public Map<Language, FileContentDTO> getCertificateContents() {
        final Map<Language, FileContentDTO> contents = new EnumMap<>(Language.class);
        for (final TutorLanguageForm language : languages) {
            final FileContentDTO content = FormValues.fileOf(certificates.get(language.getLanguage()),
                    FileFormat.DOCUMENTS);
            if (content != null) {
                contents.put(language.getLanguage(), content);
            }
        }
        return contents;
    }

    public TutorPublicationDTO toPublication() {
        final List<LanguageOffer> offers = languages.stream()
                .map(TutorLanguageForm::toOffer)
                .collect(Collectors.toList());

        return TutorPublicationDTO.builder()
                .presentation(getPresentation())
                .modalities(getModalities())
                .categories(getCategories())
                .neighborhoodId(getNeighborhoodId())
                .hourlyRate(getHourlyRate())
                .minAdvanceDays(minAdvanceDays != null ? minAdvanceDays : DEFAULT_MIN_ADVANCE_DAYS)
                .maxAdvanceDays(maxAdvanceDays != null ? maxAdvanceDays : DEFAULT_MAX_ADVANCE_DAYS)
                .languages(offers)
                .availability(fromSlotGrid(availability))
                .profilePhoto(FormValues.fileOf(profilePhoto, FileFormat.IMAGES))
                .certificates(getCertificateContents())
                .removedCertificates(getRemovedCertificates())
                .build();
    }
    
    /**
     * Collapses the grid into the contiguous ranges it stands for, one per run
     * of marked blocks, sorted by day and time. Expects a valid grid.
     */
    public static List<WeeklyTimeRange> fromSlotGrid(final boolean[][] grid) {
        final List<WeeklyTimeRange> ranges = new ArrayList<>();
        for (short day = 0; day < grid.length; day++) {
            int slot = 0;
            while (slot < grid[day].length) {
                if (!grid[day][slot]) {
                    slot++;
                    continue;
                }
                final int first = slot;
                while (slot < grid[day].length && grid[day][slot]) {
                    slot++;
                }
                ranges.add(new WeeklyTimeRange(day, timeOf(first), timeOf(slot)));
            }
        }
        return ranges;
    }

    /**
     * Inverse of {@link #fromSlotGrid(boolean[][])}: a block is marked when a
     * range covers it whole.
     */
    public static boolean[][] toSlotGrid(final Collection<WeeklyTimeRange> ranges) {
        final boolean[][] grid = new boolean[Tutor.DAYS_PER_WEEK][Tutor.SLOTS_PER_DAY];
        for (final WeeklyTimeRange range : ranges) {
            final int from = WeeklyTimeRange.minutesOf(range.getTimeStart()) / Tutor.SLOT_MINUTES;
            final int to = WeeklyTimeRange.minutesOf(range.getTimeEnd()) / Tutor.SLOT_MINUTES;
            for (int slot = from; slot < to; slot++) {
                grid[range.getWeekday()][slot] = true;
            }
        }
        return grid;
    }

    /** Time of a block boundary. */
    private static LocalTime timeOf(final int boundary) {
        return WeeklyTimeRange.timeAtMinute(boundary * Tutor.SLOT_MINUTES);
    }

}
