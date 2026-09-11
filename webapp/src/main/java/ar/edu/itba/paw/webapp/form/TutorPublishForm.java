package ar.edu.itba.paw.webapp.form;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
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
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.webapp.form.validation.NeighborhoodRequiredWhenPresencial;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhoto;

// No message="..." anywhere here: every error shows via the Spring-generated
// code (e.g. NotBlank.tutorPublishForm.name, NotNull.hourlyRate) resolved
// against messages.properties — see T5.3.
/** Alta de perfil de tutor: {@code /nuevo-tutor}. */
@NeighborhoodRequiredWhenPresencial
public class TutorPublishForm {

    @NotBlank
    @Size(max = 120)
    private String name;

    @NotNull
    @DecimalMin(value = "0")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal hourlyRate;

    // Vacio por default, como languages/availability: nada pre-tildado, y una
    // submission sin ningun checkbox de modalidad no manda el parametro, asi
    // que el binder deja el default y @NotEmpty lo agarra.
    @NotEmpty
    private Set<Modality> modalities = EnumSet.noneOf(Modality.class);

    // El id de un barrio del catálogo (ver NeighborhoodService). Sólo obligatorio
    // si el tutor es presencial: lo chequea @NeighborhoodRequiredWhenPresencial.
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

    public String getName() { return trimmed(name); }
    public void setName(final String name) { this.name = name; }

    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }

    public Set<Modality> getModalities() { return modalities; }
    public void setModalities(final Set<Modality> modalities) { this.modalities = modalities; }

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
                .name(getName())
                .presentation(getPresentation())
                .modalities(getModalities())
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
            throw new UncheckedIOException("No se pudo leer la foto de perfil subida", e);
        }
    }

    private static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }
}
