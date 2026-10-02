package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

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

    private final long userId;
    private final String email;
    private final String password;
    private final String name;
    private final String description;
    private final String locale;
    private final ZoneId timezone;
    private final OffsetDateTime createdAt;
    private final Long profileImageId;
    private final Language nativeLanguage;
    private final Set<Role> roles;
    private final Boolean enabled;

    public User(
            final long userId,
            final String email,
            final String password,
            final String name,
            final String description,
            final String locale,
            final ZoneId timezone,
            final OffsetDateTime createdAt,
            final Boolean enabled
    ) {
        this(userId, email, password, name, description, locale, timezone, createdAt, null, null, enabled);
    }

    /**
     * A user as the {@code users} row alone describes it: no roles yet. The
     * DAO of that table does not own {@code user_roles}, so the roles are
     * attached afterwards with {@link #withRoles(Set)}.
     */
    public User(
            final long userId,
            final String email,
            final String password,
            final String name,
            final String description,
            final String locale,
            final ZoneId timezone,
            final OffsetDateTime createdAt,
            final Long profileImageId,
            final Language nativeLanguage,
            final Boolean enabled
    ) {
        this(userId, email, password, name, description, locale, timezone, createdAt, profileImageId,
                nativeLanguage, EnumSet.noneOf(Role.class), enabled);
    }

    public User(
            final long userId,
            final String email,
            final String password,
            final String name,
            final String description,
            final String locale,
            final ZoneId timezone,
            final OffsetDateTime createdAt,
            final Long profileImageId,
            final Language nativeLanguage,
            final Set<Role> roles,
            final Boolean enabled
    ) {
        this.userId = userId;
        this.email = email;
        this.password = password;
        this.name = name;
        this.description = description;
        this.locale = locale;
        this.timezone = timezone;
        this.createdAt = createdAt;
        this.profileImageId = profileImageId;
        this.nativeLanguage = nativeLanguage;
        this.roles = roles;
        this.enabled = enabled;
    }

    public long getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getLocale() { return locale; }
    /** The zone this user reads every date and time in; a tutor writes their agenda in it. */
    public ZoneId getTimezone() { return timezone; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    /** Null when the user never uploaded a profile photo. */
    public Long getProfileImageId() { return profileImageId; }
    /** Null when the user never said which language they already speak. */
    public Language getNativeLanguage() { return nativeLanguage; }
    public Set<Role> getRoles() { return roles; }
    public Boolean getEnabled() { return enabled; }

    /** The same user with {@code roles} attached; every other field is kept. */
    public User withRoles(final Set<Role> roles) {
        return new User(userId, email, password, name, description, locale, timezone, createdAt,
                profileImageId, nativeLanguage, roles, enabled);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        return userId == ((User) o).userId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }

    /** No password nor hash: this toString ends up in the logs. */
    @Override
    public String toString() {
        return "User{id=" + userId + ", email=" + email + "}";
    }
}
