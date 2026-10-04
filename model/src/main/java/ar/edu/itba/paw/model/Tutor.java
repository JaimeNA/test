package ar.edu.itba.paw.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Tutor profile. It shares its id with the {@link User} that owns it
 * ({@code tutor_profiles} and {@code users} share the PK) and carries that user
 * along, so the view has the name and the email without a second query.
 *
 * Which collections are loaded depends on what the tutor was asked for: the
 * listing brings the languages (the card shows them) and not the availability;
 * the tutor page brings both.
 */
public class Tutor {

    /** The agenda is marked in 30' blocks, but a class lasts one hour. */
    public static final short DEFAULT_MINUTES_PER_CLASS = 60;
    public static final int SLOT_MINUTES = 30;
    public static final int MINUTES_PER_DAY = 24 * 60;
    public static final int SLOTS_PER_DAY = MINUTES_PER_DAY / SLOT_MINUTES;
    public static final int DAYS_PER_WEEK = 7;

    private final long id;
    private final User user;
    private final String headline;
    private final String presentation;
    private final boolean published;
    private final short minutesPerClass;
    private final Set<Modality> modalities;
    private final Set<TutorCategory> categories;
    private final Neighborhood neighborhood;
    private final OffsetDateTime createdAt;
    private final List<TutorLanguage> languages;
    private final List<WeeklyTimeRange> availability;
    private final RatingSummary rating;

    private Tutor(final Builder builder) {
        this.id = builder.id;
        this.user = builder.user;
        this.headline = builder.headline;
        this.presentation = builder.presentation;
        this.published = builder.published;
        this.minutesPerClass = builder.minutesPerClass;
        this.modalities = Collections.unmodifiableSet(builder.modalities);
        this.categories = Collections.unmodifiableSet(builder.categories);
        this.neighborhood = builder.neighborhood;
        this.createdAt = builder.createdAt;
        this.languages = Collections.unmodifiableList(builder.languages);
        this.availability = Collections.unmodifiableList(builder.availability);
        this.rating = builder.rating;
    }

    public long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getHeadline() {
        return headline;
    }

    public String getPresentation() {
        return presentation;
    }

    public boolean isPublished() {
        return published;
    }

    public short getMinutesPerClass() {
        return minutesPerClass;
    }

    public Set<Modality> getModalities() {
        return modalities;
    }

    public boolean isVirtual() {
        return modalities.contains(Modality.VIRTUAL);
    }

    public boolean isPresencial() {
        return modalities.contains(Modality.PRESENCIAL);
    }

    /** What the tutor specializes in; empty when they picked none. */
    public Set<TutorCategory> getCategories() {
        return categories;
    }

    /**
     * Where the tutor teaches in person; {@code null} when they only teach online.
     */
    public Neighborhood getNeighborhood() {
        return neighborhood;
    }

    /**
     * One photo per user: the tutor page shows the account's photo, null if they
     * never uploaded one.
     */
    public Long getProfileImageId() {
        return user.getProfileImageId();
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public List<TutorLanguage> getLanguages() {
        return languages;
    }

    public List<WeeklyTimeRange> getAvailability() {
        return availability;
    }

    public RatingSummary getRating() {
        return rating;
    }

    /**
     * Shop-window price: the tutor charges per language, and the card shows
     * the cheapest hour they offer.
     */
    public BigDecimal getHourlyRate() {
        return languages.stream()
                .map(TutorLanguage::getHourlyRate)
                .min(Comparator.naturalOrder())
                .orElse(null);
    }

    /** The zone the agenda is written in: the tutor's own. */
    public ZoneId getTimezone() {
        return user.getTimezone();
    }

    /**
     * The published agenda as one concrete week reads in another zone: what a
     * visitor sees on the tutor page, every block shifted to their own clock.
     */
    public WeeklyGrid agendaFor(final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay);
        for (final WeeklyTimeRange range : availability) {
            grid.mark(range, getTimezone());
        }
        return grid;
    }

    private static int minutesOfDay(final ZonedDateTime moment) {
        return moment.getHour() * 60 + moment.getMinute();
    }

    public static Builder builder(final long id) {
        return new Builder(id);
    }

    public Builder toBuilder() {
        return new Builder(id)
                .user(user)
                .headline(headline)
                .presentation(presentation)
                .published(published)
                .minutesPerClass(minutesPerClass)
                .modalities(modalities)
                .categories(categories)
                .neighborhood(neighborhood)
                .createdAt(createdAt)
                .languages(languages)
                .availability(availability)
                .rating(rating);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Tutor))
            return false;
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
        private Set<TutorCategory> categories = EnumSet.noneOf(TutorCategory.class);
        private Neighborhood neighborhood;
        private OffsetDateTime createdAt;
        private List<TutorLanguage> languages = Collections.emptyList();
        private List<WeeklyTimeRange> availability = Collections.emptyList();
        private RatingSummary rating = RatingSummary.EMPTY;

        private Builder(final long id) {
            this.id = id;
        }

        public Builder user(final User user) {
            this.user = user;
            return this;
        }

        public Builder headline(final String headline) {
            this.headline = headline;
            return this;
        }

        public Builder presentation(final String presentation) {
            this.presentation = presentation;
            return this;
        }

        public Builder published(final boolean published) {
            this.published = published;
            return this;
        }

        public Builder minutesPerClass(final short minutesPerClass) {
            this.minutesPerClass = minutesPerClass;
            return this;
        }

        public Builder modalities(final Set<Modality> modalities) {
            this.modalities = modalities;
            return this;
        }

        public Builder categories(final Set<TutorCategory> categories) {
            this.categories = categories;
            return this;
        }

        public Builder neighborhood(final Neighborhood neighborhood) {
            this.neighborhood = neighborhood;
            return this;
        }

        public Builder createdAt(final OffsetDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder languages(final List<TutorLanguage> languages) {
            this.languages = languages;
            return this;
        }

        public Builder availability(final List<WeeklyTimeRange> availability) {
            this.availability = availability;
            return this;
        }

        public Builder rating(final RatingSummary rating) {
            this.rating = rating;
            return this;
        }

        public Tutor build() {
            return new Tutor(this);
        }
    }
}
