package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;

/** Owner of the {@code users} table and of the languages each user is learning ({@code student_languages}). */
public interface UserDao {

    /**
     * Registers a user in the given locale and time zone, already pointing at
     * its profile photo ({@code profileImageId} may be null: no photo yet).
     * The email is unique: if it already exists the insert fails with
     * {@code DuplicateKeyException} instead of querying first (avoids the
     * "look up, then insert" TOCTOU).
     */
    User create(String email, String name, String password, AppLocale locale, ZoneId timezone, Long profileImageId);

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    /** The users with the given ids, in no particular order, without their roles; empty for no ids. */
    List<User> findByIds(Collection<Long> userIds);

    /**
     * Updates the editable profile fields; never touches the password.
     * {@code profileImageId}/{@code nativeLanguage} may be null (no
     * photo / no native language said yet).
     */
    void update(long userId, String name, AppLocale locale, ZoneId timezone,
                Long profileImageId, Language nativeLanguage);

    /** Replaces every notification switch of the user at once. */
    void updateNotificationPreferences(User user, NotificationPreferences preferences);

    /**
     * Replaces only the profile photo. Every flow that uploads one (the
     * account page, publishing or editing a tutor profile) lands here: a
     * user has a single photo, whatever page they changed it from.
     */
    void updateProfileImage(long userId, long profileImageId);

    /** Updates only the password hash. */
    void updatePassword(long userId, String passwordHash);

    void enable(final long userId);

    /** The languages the user is learning; empty if none. */
    List<StudentLanguage> findLanguages(long userId);

    /** Replaces every language the user is learning with the given ones; an empty list clears them. */
    void replaceLanguages(long userId, List<StudentLanguage> languages);
}
