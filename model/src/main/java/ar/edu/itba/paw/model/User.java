package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Embedded;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.JoinTable;
import javax.persistence.ManyToMany;
import javax.persistence.ManyToOne;
import javax.persistence.OneToMany;
import javax.persistence.Table;

import ar.edu.itba.paw.model.converter.AppLocaleCodeConverter;
import ar.edu.itba.paw.model.converter.LanguageCodeConverter;

@Entity
@Table(name = "users")
public class User {

    /**
     * The zone a user is assumed to live in until they say otherwise: what a
     * new account gets, and the clock an anonymous visitor reads the site in.
     * Mirrors the column default of {@code users.timezone}.
     */
    public static final ZoneId DEFAULT_TIMEZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    /**
     * The form an email is stored and looked up in. An address identifies one
     * account whatever case it is typed in, so "Ana@Mail.com" and
     * "ana@mail.com" must hit the same row and never create two.
     */
    public static String normalizeEmail(final String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private long userId;

    @Column(length = 254, nullable = false, unique = true)
    private String email;

    @Column(length = 60)
    private String password;

    @Column(length = 120, nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Convert(converter = AppLocaleCodeConverter.class)
    @Column(length = 10, nullable = false)
    private AppLocale locale;

    /** The zone's region id ("Europe/Madrid"); {@link #getTimezone()} turns it back into a ZoneId. */
    @Column(length = 50, nullable = false)
    private String timezone;

    // Spelled out so validation also accepts it on HSQLDB, which reports a
    // timestamptz column as "TIMESTAMP WITH TIME ZONE" rather than as TIMESTAMP.
    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime createdAt;

    /** Lazy: the bytes live in {@code images} and user queries never load them. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_image_id")
    private Image profileImage;

    @Convert(converter = LanguageCodeConverter.class)
    @Column(name = "native_language_code", length = 8)
    private Language nativeLanguage;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<RoleEntity> roleEntities = new HashSet<>();

    @Column(nullable = false)
    private boolean enabled;

    @Embedded
    private NotificationPreferences notificationPreferences;

    /**
     * The languages this user studies. Lazy, so it only comes loaded where
     * a query fetches it or inside a transaction.
     */
    @OneToMany(mappedBy = "student", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudentLanguage> languages = new ArrayList<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "favorite_tutors",
            joinColumns = @JoinColumn(name = "student_id"),
            inverseJoinColumns = @JoinColumn(name = "tutor_id")
    )
    private Set<Tutor> favoriteTutors = new HashSet<>();

    protected User() {
        // For Hibernate.
    }

    /** A new account, before it is stored: not verified yet, created now. */
    public User(
            final String email,
            final String password,
            final String name,
            final AppLocale locale,
            final ZoneId timezone,
            final Image profileImage
    ) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.locale = locale;
        this.timezone = timezone.getId();
        this.createdAt = OffsetDateTime.now();
        this.profileImage = profileImage;
        this.enabled = false;
        this.notificationPreferences = NotificationPreferences.allEnabled();
    }

    public User(
            final long userId,
            final String email,
            final String password,
            final String name,
            final String description,
            final AppLocale locale,
            final ZoneId timezone,
            final OffsetDateTime createdAt,
            final boolean enabled
    ) {
        this(userId, email, password, name, description, locale, timezone, createdAt, null, null, enabled,
                NotificationPreferences.allEnabled());
    }

    public User(
            final long userId,
            final String email,
            final String password,
            final String name,
            final String description,
            final AppLocale locale,
            final ZoneId timezone,
            final OffsetDateTime createdAt,
            final Image profileImage,
            final Language nativeLanguage,
            final boolean enabled,
            final NotificationPreferences notificationPreferences
    ) {
        this(userId, email, password, name, description, locale, timezone, createdAt, profileImage,
                nativeLanguage, EnumSet.noneOf(Role.class), enabled, notificationPreferences);
    }

    public User(
            final long userId,
            final String email,
            final String password,
            final String name,
            final String description,
            final AppLocale locale,
            final ZoneId timezone,
            final OffsetDateTime createdAt,
            final Image profileImage,
            final Language nativeLanguage,
            final Set<Role> roles,
            final boolean enabled,
            final NotificationPreferences notificationPreferences
    ) {
        this.userId = userId;
        this.email = email;
        this.password = password;
        this.name = name;
        this.description = description;
        this.locale = locale;
        this.timezone = timezone.getId();
        this.createdAt = createdAt;
        this.profileImage = profileImage;
        this.nativeLanguage = nativeLanguage;
        this.roleEntities = new HashSet<>();
        if (roles != null) {
            for (final Role role : roles) {
                this.roleEntities.add(new RoleEntity(role));
            }
        }
        this.enabled = enabled;
        this.notificationPreferences = notificationPreferences;
    }

    public long getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    /** The language this user reads the site and their mails in. */
    public AppLocale getLocale() { return locale; }
    /** The zone this user reads every date and time in; a tutor writes their agenda in it. */
    public ZoneId getTimezone() { return ZoneId.of(timezone); }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    /** Null when the user never uploaded a profile photo. */
    public Image getProfileImage() { return profileImage; }
    /** Null when the user never uploaded a profile photo; reads the proxy id without loading bytes. */
    public Long getProfileImageId() { return profileImage == null ? null : profileImage.getImageId(); }
    /** Null when the user never said which language they already speak. */
    public Language getNativeLanguage() { return nativeLanguage; }
    public Set<Role> getRoles() {
        final Set<Role> result = EnumSet.noneOf(Role.class);
        for (final RoleEntity entity : roleEntities) {
            result.add(entity.getRole());
        }
        return result;
    }
    /** Whether the account verified its email; until then it signs in with no roles. */
    public boolean isEnabled() { return enabled; }
    /** Which categories of notifications this user wants. */
    public NotificationPreferences getNotificationPreferences() { return notificationPreferences; }

    /** Whether a notification of {@code category} (mail or in-app) reaches this user. */
    public boolean wantsNotification(final NotificationCategory category) {
        return notificationPreferences.allows(category);
    }

    /** The level this user has in {@code language}; empty when they do not study it. */
    public Optional<ProficiencyLevel> findLevel(final Language language) {
        return languages.stream()
                .filter(studied -> studied.getLanguage() == language)
                .map(StudentLanguage::getLevel)
                .findFirst();
    }

    public void addRole(final RoleEntity role) {
        this.roleEntities.add(role);
    }

    public void removeRole(final RoleEntity role) {
        this.roleEntities.remove(role);
    }

    public void clearLanguages() {
        this.languages.clear();
    }

    public void addLanguages(final List<StudentLanguage> newLanguages) {
        for (final StudentLanguage language : newLanguages) {
            this.languages.add(new StudentLanguage(this, language.getLanguage(), language.getLevel(), language.getGoal()));
        }
    }

    /** Whether the tutor was not among the favorites yet. */
    public boolean addFavoriteTutor(final Tutor tutor) {
        return this.favoriteTutors.add(tutor);
    }

    public void removeFavoriteTutor(final Tutor tutor) {
        this.favoriteTutors.remove(tutor);
    }

    // The changes below are for UserDao only: on a managed instance Hibernate
    // writes them at flush (dirty checking), so a change made anywhere else
    // inside a transaction would also end up in the database.

    /** The editable profile fields; never the password. */
    public void updateProfile(final String name, final AppLocale locale, final ZoneId timezone,
                              final Image profileImage, final Language nativeLanguage) {
        this.name = name;
        this.locale = locale;
        this.timezone = timezone.getId();
        this.profileImage = profileImage;
        this.nativeLanguage = nativeLanguage;
    }

    public void changeNotificationPreferences(final NotificationPreferences notificationPreferences) {
        this.notificationPreferences = notificationPreferences;
    }

    public void changeProfileImage(final Image profileImage) {
        this.profileImage = profileImage;
    }

    public void changePassword(final String passwordHash) {
        this.password = passwordHash;
    }

    public void enable() {
        this.enabled = true;
    }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        return getUserId() == ((User) o).getUserId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getUserId());
    }

    /** No password nor hash: this toString ends up in the logs. */
    @Override
    public String toString() {
        return "User{id=" + userId + ", email=" + email + "}";
    }
}
