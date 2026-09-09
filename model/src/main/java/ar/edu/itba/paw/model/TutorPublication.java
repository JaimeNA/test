package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Todo lo que hace falta para publicar un perfil de tutor en una sola
 * operacion: los datos de la persona, los idiomas que ensena, su
 * disponibilidad semanal y (opcionalmente) la foto de perfil.
 *
 * Es el objeto de entrada de {@code TutorService#publish}: la capa web arma
 * uno a partir del form y el service lo reparte entre usuario, perfil,
 * idiomas, disponibilidad e imagen dentro de una unica transaccion.
 */
public class TutorPublication {

    private final String name;
    private final String email;
    private final String presentation;
    private final Set<Modality> modalities;
    private final Long neighborhoodId;
    private final BigDecimal hourlyRate;
    private final List<LanguageOffer> languages;
    private final List<TimeSlot> availability;
    private final byte[] profilePhoto;

    private TutorPublication(final Builder builder) {
        this.name = builder.name;
        this.email = builder.email;
        this.presentation = builder.presentation;
        this.modalities = Collections.unmodifiableSet(builder.modalities);
        this.neighborhoodId = builder.neighborhoodId;
        this.hourlyRate = builder.hourlyRate;
        this.languages = Collections.unmodifiableList(builder.languages);
        this.availability = Collections.unmodifiableList(builder.availability);
        this.profilePhoto = builder.profilePhoto;
    }

    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPresentation() { return presentation; }
    public Set<Modality> getModalities() { return modalities; }
    public Long getNeighborhoodId() { return neighborhoodId; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public List<LanguageOffer> getLanguages() { return languages; }
    public List<TimeSlot> getAvailability() { return availability; }
    public byte[] getProfilePhoto() { return profilePhoto; }

    public boolean hasProfilePhoto() {
        return profilePhoto != null && profilePhoto.length > 0;
    }

    /** The neighborhood only matters when the tutor teaches in person. */
    public Long getEffectiveNeighborhoodId() {
        return modalities.contains(Modality.PRESENCIAL) ? neighborhoodId : null;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {

        private String name;
        private String email;
        private String presentation;
        private Set<Modality> modalities = EnumSet.of(Modality.VIRTUAL);
        private Long neighborhoodId;
        private BigDecimal hourlyRate = BigDecimal.ZERO;
        private List<LanguageOffer> languages = Collections.emptyList();
        private List<TimeSlot> availability = Collections.emptyList();
        private byte[] profilePhoto;

        private Builder() { }

        public Builder name(final String name) { this.name = name; return this; }
        public Builder email(final String email) { this.email = email; return this; }
        public Builder presentation(final String presentation) { this.presentation = presentation; return this; }
        public Builder modalities(final Set<Modality> modalities) { this.modalities = modalities; return this; }
        public Builder neighborhoodId(final Long neighborhoodId) { this.neighborhoodId = neighborhoodId; return this; }
        public Builder hourlyRate(final BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; return this; }
        public Builder languages(final List<LanguageOffer> languages) { this.languages = languages; return this; }
        public Builder availability(final List<TimeSlot> availability) { this.availability = availability; return this; }
        public Builder profilePhoto(final byte[] profilePhoto) { this.profilePhoto = profilePhoto; return this; }

        public TutorPublication build() { return new TutorPublication(this); }
    }
}
