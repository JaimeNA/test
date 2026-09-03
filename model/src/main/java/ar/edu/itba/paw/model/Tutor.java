package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Perfil de tutor. Comparte id con el {@link User} dueno del perfil
 * ({@code tutor_profiles} y {@code users} comparten PK), y lo trae al lado
 * para que la vista tenga el nombre y el mail sin una consulta aparte.
 *
 * Las colecciones se cargan segun para que se pida el tutor: el listado trae
 * los idiomas (la card los muestra) y no la disponibilidad; la pantalla de un
 * tutor trae las dos.
 */
public class Tutor {

    /** La agenda se marca en bloques de 30', pero una clase dura una hora. */
    public static final short DEFAULT_MINUTES_PER_CLASS = 60;

    private static final int DAY_START_HOUR = 0;
    private static final int DAY_END_HOUR = 24;

    private final long id;
    private final User user;
    private final String headline;
    private final String presentation;
    private final boolean published;
    private final short minutesPerClass;
    private final Set<Modality> modalities;
    private final String address;
    private final Long profileImageId;
    private final LocalDateTime createdAt;
    private final List<TutorLanguage> languages;
    private final List<WeeklyTimeRange> availability;

    private Tutor(final Builder builder) {
        this.id = builder.id;
        this.user = builder.user;
        this.headline = builder.headline;
        this.presentation = builder.presentation;
        this.published = builder.published;
        this.minutesPerClass = builder.minutesPerClass;
        this.modalities = Collections.unmodifiableSet(builder.modalities);
        this.address = builder.address;
        this.profileImageId = builder.profileImageId;
        this.createdAt = builder.createdAt;
        this.languages = Collections.unmodifiableList(builder.languages);
        this.availability = Collections.unmodifiableList(builder.availability);
    }

    public long getId() { return id; }
    public User getUser() { return user; }
    public String getHeadline() { return headline; }
    public String getPresentation() { return presentation; }
    public boolean isPublished() { return published; }
    public short getMinutesPerClass() { return minutesPerClass; }
    public Set<Modality> getModalities() { return modalities; }
    public boolean isVirtual() { return modalities.contains(Modality.VIRTUAL); }
    public boolean isPresencial() { return modalities.contains(Modality.PRESENCIAL); }
    public String getAddress() { return address; }
    public Long getProfileImageId() { return profileImageId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<TutorLanguage> getLanguages() { return languages; }
    public List<WeeklyTimeRange> getAvailability() { return availability; }

    /**
     * Precio de vidriera: el tutor cobra por idioma, y la card muestra desde
     * cuanto sale una hora con el.
     */
    public BigDecimal getHourlyRate() {
        return languages.stream()
                .map(TutorLanguage::getHourlyRate)
                .min(Comparator.naturalOrder())
                .orElse(null);
    }

    /** Primera hora de la agenda semanal, para acotar la grilla de la vista. */
    public int getAgendaStartHour() {
        return availability.stream()
                .mapToInt(range -> range.getTimeStart().getHour())
                .min()
                .orElse(DAY_START_HOUR);
    }

    /** Ultima hora de la agenda semanal (exclusiva), redondeada hacia arriba. */
    public int getAgendaEndHour() {
        return availability.stream()
                .mapToInt(Tutor::endHourOf)
                .max()
                .orElse(DAY_END_HOUR);
    }

    /** Grilla {@code [dia][bloque]} de la disponibilidad, como la dibuja la vista. */
    public boolean[][] getAvailabilityGrid() {
        return WeeklyTimeRange.toSlotGrid(availability);
    }

    private static int endHourOf(final WeeklyTimeRange range) {
        final int hour = range.getTimeEnd().getHour();
        return range.getTimeEnd().getMinute() == 0 && range.getTimeEnd().getSecond() == 0 ? hour : hour + 1;
    }

    public static Builder builder(final long id) {
        return new Builder(id);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tutor)) return false;
        return id == ((Tutor) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Tutor{id=" + id + ", headline=" + headline + "}";
    }

    public static class Builder {

        private final long id;
        private User user;
        private String headline;
        private String presentation;
        private boolean published;
        private short minutesPerClass = DEFAULT_MINUTES_PER_CLASS;
        private Set<Modality> modalities = EnumSet.of(Modality.VIRTUAL);
        private String address;
        private Long profileImageId;
        private LocalDateTime createdAt;
        private List<TutorLanguage> languages = Collections.emptyList();
        private List<WeeklyTimeRange> availability = Collections.emptyList();

        private Builder(final long id) {
            this.id = id;
        }

        public Builder user(final User user) { this.user = user; return this; }
        public Builder headline(final String headline) { this.headline = headline; return this; }
        public Builder presentation(final String presentation) { this.presentation = presentation; return this; }
        public Builder published(final boolean published) { this.published = published; return this; }
        public Builder minutesPerClass(final short minutesPerClass) { this.minutesPerClass = minutesPerClass; return this; }
        public Builder modalities(final Set<Modality> modalities) { this.modalities = modalities; return this; }
        public Builder address(final String address) { this.address = address; return this; }
        public Builder profileImageId(final Long profileImageId) { this.profileImageId = profileImageId; return this; }
        public Builder createdAt(final LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder languages(final List<TutorLanguage> languages) { this.languages = languages; return this; }
        public Builder availability(final List<WeeklyTimeRange> availability) { this.availability = availability; return this; }

        public Tutor build() { return new Tutor(this); }
    }
}
