package ar.edu.itba.paw.model;

import ar.edu.itba.paw.model.dto.RatingSummaryDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import javax.persistence.CascadeType;
import javax.persistence.CollectionTable;
import javax.persistence.Column;
import javax.persistence.ElementCollection;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.OneToMany;
import javax.persistence.OneToOne;
import javax.persistence.OrderBy;
import javax.persistence.Table;
import javax.persistence.Transient;

/**
 * Tutor profile. It shares its id with the {@link User} that owns it
 * ({@code tutor_profiles} and {@code users} share the PK) and carries that user
 * along, so the view has the name and the email without a second query.
 *
 * Every relation is lazy: which ones come loaded depends on what the tutor
 * was asked for. The availability is not a mapped collection: only the slots
 * current today count, so {@code TutorDao} reads them with that filter and
 * attaches them (the tutor page shows them, the listing does not).
 *
 * The id is the user's, not generated, so {@code persist} does not insert the
 * row right away: Hibernate writes it at the next flush, or right before the
 * IDENTITY insert of a language or a slot that references it. No JDBC DAO
 * reads {@code tutor_profiles} in the transaction that creates it.
 */
@Entity
@Table(name = "tutor_profiles")
public class Tutor {

    /** The agenda is marked in 30' blocks, but a class lasts one hour. */
    public static final short DEFAULT_MINUTES_PER_CLASS = 60;
    public static final int SLOT_MINUTES = 30;
    public static final int MINUTES_PER_DAY = 24 * 60;
    public static final int SLOTS_PER_DAY = MINUTES_PER_DAY / SLOT_MINUTES;
    public static final int DAYS_PER_WEEK = 7;

    public static final int DEFAULT_MIN_ADVANCE_DAYS = 1;
    public static final int DEFAULT_MAX_ADVANCE_DAYS = 30;
    public static final int MIN_ADVANCE_DAYS_LOWER_LIMIT = 1;
    public static final int MIN_ADVANCE_DAYS_UPPER_LIMIT = 30;
    public static final int MAX_ADVANCE_DAYS_LOWER_LIMIT = 1;
    public static final int MAX_ADVANCE_DAYS_UPPER_LIMIT = 365;

    public static final String NOTIFICATION_SCHEDULE = "0 0 12 * * ?";

    /** The user's id, assigned when the profile is created: the user owns the row, so its column is the id. */
    @Id
    @Column(name = "tutor_id")
    private long id;

    /** Read-only: its column is the id above, which is what gets written. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tutor_id", insertable = false, updatable = false)
    private User user;

    @Column(length = 140)
    private String headline;

    @Column(columnDefinition = "TEXT")
    private String presentation;

    /**
     * Whether students see the profile. False while the tutor has paused their
     * publication: the profile and its classes are kept, it only stops being
     * listed and taking new requests.
     */
    @Column(nullable = false)
    private boolean published;

    @Column(name = "minutes_per_class", nullable = false)
    private short minutesPerClass;

    @Column(name = "min_advance_days", nullable = false)
    private int minAdvanceDays = DEFAULT_MIN_ADVANCE_DAYS;

    @Column(name = "max_advance_days", nullable = false)
    private int maxAdvanceDays = DEFAULT_MAX_ADVANCE_DAYS;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "tutor_modalities", joinColumns = @JoinColumn(name = "tutor_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "modality", length = 20, nullable = false)
    private Set<Modality> modalities = EnumSet.of(Modality.VIRTUAL);

    /** Stored in {@code tutor_categories}; changed only through {@link #replaceCategories}. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "tutor_categories", joinColumns = @JoinColumn(name = "tutor_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 30, nullable = false)
    private Set<TutorCategory> categories = EnumSet.noneOf(TutorCategory.class);

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "neighborhood_id")
    private Neighborhood neighborhood;

    // Spelled out so validation also accepts it on HSQLDB (see User#createdAt).
    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime createdAt;

    /**
     * Each language writes its own {@code tutor_id} ({@link TutorLanguage#getTutorId()}),
     * so the key is read-only here. New languages are persisted along with the
     * tutor and the ones it stops offering are deleted (see {@link #offerLanguages}).
     */
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.PERSIST, orphanRemoval = true)
    @JoinColumn(name = "tutor_id", insertable = false, updatable = false)
    @OrderBy("language")
    private List<TutorLanguage> languages = new ArrayList<>();

    /** The slots current today, attached by {@code TutorDao} when the page needs them. */
    @Transient
    private List<WeeklyTimeRange> availability = Collections.emptyList();

    /** Not stored with the profile: the service attaches it from the reviews. */
    @Transient
    private RatingSummaryDTO rating = RatingSummaryDTO.EMPTY;

    protected Tutor() {
        // For Hibernate.
    }

    private Tutor(final Builder builder) {
        this.id = builder.id;
        this.user = builder.user;
        this.headline = builder.headline;
        this.presentation = builder.presentation;
        this.published = builder.published;
        this.minutesPerClass = builder.minutesPerClass;
        this.minAdvanceDays = builder.minAdvanceDays;
        this.maxAdvanceDays = builder.maxAdvanceDays;
        this.modalities = builder.modalities;
        this.categories = builder.categories;
        this.neighborhood = builder.neighborhood;
        this.createdAt = builder.createdAt;
        this.languages = builder.languages;
        this.availability = builder.availability;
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

    public int getMinAdvanceDays() {
        return minAdvanceDays;
    }

    public int getMaxAdvanceDays() {
        return maxAdvanceDays;
    }

    public Set<Modality> getModalities() {
        return Collections.unmodifiableSet(modalities);
    }

    public boolean isVirtual() {
        return modalities.contains(Modality.VIRTUAL);
    }

    public boolean isPresencial() {
        return modalities.contains(Modality.PRESENCIAL);
    }

    /** What the tutor specializes in; empty when they picked none. */
    public Set<TutorCategory> getCategories() {
        return Collections.unmodifiableSet(categories);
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
        return Collections.unmodifiableList(languages);
    }

    /** The tutor's offer for that language, if they teach it. */
    public Optional<TutorLanguage> findLanguage(final Language language) {
        return languages.stream()
                .filter(offered -> offered.getLanguage() == language)
                .findFirst();
    }

    public List<WeeklyTimeRange> getAvailability() {
        return Collections.unmodifiableList(availability);
    }

    public RatingSummaryDTO getRating() {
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
        return agendaFor(zone, firstDay, null, null);
    }

    /**
     * The published agenda restricted to the tutor's valid booking window
     * [minDate, maxDate].
     */
    public WeeklyGrid agendaFor(final ZoneId zone, final LocalDate firstDay, final LocalDate minDate, final LocalDate maxDate) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay, minDate, maxDate);
        for (final WeeklyTimeRange range : availability) {
            grid.mark(range, getTimezone());
        }
        return grid;
    }

    /**
     * True when one range of the published agenda covers the whole
     * {@code [start, end)} span. The client only paints the agenda; what can be
     * booked is decided here.
     *
     * The span is an instant pair and the agenda is wall clock, so both ends are
     * read in the tutor's zone. A span is refused when it is empty or inverted,
     * when it is not aligned to the 30' grid, or when it leaves the day it starts
     * on; ending at midnight of the next day is the one exception.
     */
    public boolean coversSpan(final OffsetDateTime start, final OffsetDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return false;
        }
        final ZonedDateTime from = start.atZoneSameInstant(getTimezone());
        final ZonedDateTime to = end.atZoneSameInstant(getTimezone());
        if (from.getSecond() != 0 || from.getNano() != 0) {
            return false;
        }
        final int fromMinutes = WeeklyTimeRange.minutesOf(from.toLocalTime());
        final int toMinutes = spanEndMinutes(from, to);
        if (toMinutes < 0
                || fromMinutes % SLOT_MINUTES != 0
                || toMinutes % SLOT_MINUTES != 0) {
            return false;
        }

        final int weekday = from.getDayOfWeek().getValue() - 1;
        return availability.stream().anyMatch(range ->
                range.getWeekday() == weekday
                        && WeeklyTimeRange.minutesOf(range.getTimeStart()) <= fromMinutes
                        && toMinutes <= WeeklyTimeRange.minutesOf(range.getTimeEnd()));
    }

    /** End of the span in minutes from the start of its day, or -1 if it spills over. */
    private static int spanEndMinutes(final ZonedDateTime start, final ZonedDateTime end) {
        if (end.getSecond() != 0 || end.getNano() != 0) {
            return -1;
        }
        final int endMinutes = WeeklyTimeRange.minutesOf(end.toLocalTime());
        if (start.toLocalDate().equals(end.toLocalDate())) {
            return endMinutes;
        }
        return end.toLocalDate().equals(start.toLocalDate().plusDays(1)) && endMinutes == 0
                ? MINUTES_PER_DAY
                : -1;
    }

    public static Builder builder(final long id) {
        return new Builder(id);
    }

    /**
     * A detached copy, to attach what is not stored with the profile (the
     * rating, the current availability). It shares this tutor's collections,
     * read-only: copying them would load every lazy one.
     */
    public Builder toBuilder() {
        return new Builder(getId())
                .user(getUser())
                .headline(getHeadline())
                .presentation(getPresentation())
                .published(isPublished())
                .minutesPerClass(getMinutesPerClass())
                .minAdvanceDays(getMinAdvanceDays())
                .maxAdvanceDays(getMaxAdvanceDays())
                .modalities(getModalities())
                .categories(getCategories())
                .neighborhood(getNeighborhood())
                .createdAt(getCreatedAt())
                .languages(getLanguages())
                .availability(getAvailability())
                .rating(getRating());
    }

    // The changes below are for the DAOs only: on a managed instance Hibernate
    // writes them at flush (dirty checking), so a change made anywhere else
    // inside a transaction would also end up in the database.

    /**
     * For {@code TutorDao}. A new set rather than an edit of the current one:
     * Hibernate deletes the previous rows and inserts these.
     */
    public void updateProfile(final String headline, final String presentation, final Set<Modality> modalities,
                              final Neighborhood neighborhood, final int minAdvanceDays, final int maxAdvanceDays) {
        this.headline = headline;
        this.presentation = presentation;
        this.modalities = new HashSet<>(modalities);
        this.neighborhood = neighborhood;
        this.minAdvanceDays = minAdvanceDays;
        this.maxAdvanceDays = maxAdvanceDays;
    }

    /**
     * For {@code TutorDao}: the tutor now offers exactly these languages, all
     * at the same rate. A language it already offered keeps its row and is
     * updated in place; the others are added or removed. Deleting and
     * re-inserting a kept language would clash with
     * {@code UNIQUE (tutor_id, language_code)}: Hibernate inserts the new
     * IDENTITY row as soon as it persists it, before deleting the old one.
     */
    public void offerLanguages(final List<LanguageOffer> offers, final BigDecimal hourlyRate, final String currency) {
        final Map<Language, LanguageOffer> pending = new LinkedHashMap<>();
        offers.forEach(offer -> pending.put(offer.getLanguage(), offer));

        languages.removeIf(language -> !pending.containsKey(language.getLanguage()));
        for (final TutorLanguage language : languages) {
            language.update(pending.remove(language.getLanguage()), hourlyRate, currency);
        }
        pending.values().forEach(offer -> languages.add(new TutorLanguage(getId(), offer, hourlyRate, currency)));
    }

    /**
     * For {@code TutorDao}, the owner of {@code tutor_categories}. A new set,
     * like the modalities in {@link #updateProfile}.
     */
    public void replaceCategories(final Set<TutorCategory> categories) {
        this.categories = new HashSet<>(categories);
    }

    /** For {@code TutorDao}: pauses ({@code false}) or resumes ({@code true}) the publication. */
    public void changePublished(final boolean published) {
        this.published = published;
    }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Tutor))
            return false;
        return getId() == ((Tutor) o).getId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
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
        private int minAdvanceDays = DEFAULT_MIN_ADVANCE_DAYS;
        private int maxAdvanceDays = DEFAULT_MAX_ADVANCE_DAYS;
        private Set<Modality> modalities = EnumSet.of(Modality.VIRTUAL);
        private Set<TutorCategory> categories = EnumSet.noneOf(TutorCategory.class);
        private Neighborhood neighborhood;
        private OffsetDateTime createdAt;
        private List<TutorLanguage> languages = new ArrayList<>();
        private List<WeeklyTimeRange> availability = Collections.emptyList();
        private RatingSummaryDTO rating = RatingSummaryDTO.EMPTY;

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

        public Builder minAdvanceDays(final int minAdvanceDays) {
            this.minAdvanceDays = minAdvanceDays;
            return this;
        }

        public Builder maxAdvanceDays(final int maxAdvanceDays) {
            this.maxAdvanceDays = maxAdvanceDays;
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

        public Builder rating(final RatingSummaryDTO rating) {
            this.rating = rating;
            return this;
        }

        public Tutor build() {
            return new Tutor(this);
        }
    }
}
