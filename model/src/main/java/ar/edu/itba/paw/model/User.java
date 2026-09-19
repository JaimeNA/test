package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Objects;

public class User {

    /**
     * The zone a user is assumed to live in until they say otherwise: what a
     * new account gets, and the clock an anonymous visitor reads the site in.
     * Mirrors the column default of {@code users.timezone}.
     */
    public static final ZoneId DEFAULT_TIMEZONE = ZoneId.of("America/Argentina/Buenos_Aires");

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

    public User(
            final long userId,
            final String email,
            final String password,
            final String name,
            final String description,
            final String locale,
            final ZoneId timezone,
            final OffsetDateTime createdAt
    ) {
        this(userId, email, password, name, description, locale, timezone, createdAt, null, null);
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
            final Language nativeLanguage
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

    /** False for a user created without a password (silent signup). Today always true: UserServiceImpl.create() always encodes one. */
    public boolean hasPassword() {
        return password != null;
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
