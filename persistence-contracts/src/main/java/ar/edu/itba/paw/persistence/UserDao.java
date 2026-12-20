package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;

/** Owner of the {@code users} table and of the languages each user is learning ({@code student_languages}). */
public interface UserDao {

    /**
     * Registers a user in the given locale and time zone, already pointing at
     * its profile photo ({@code profileImage} may be null: no photo yet).
     * The email is unique: if it already exists the insert fails with
     * {@code DuplicateKeyException} instead of querying first (avoids the
     * "look up, then insert" TOCTOU).
     */
    User create(String email, String name, String password, AppLocale locale, ZoneId timezone, Image profileImage);

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    /** The users with the given ids, in no particular order, without their roles; empty for no ids. */
    List<User> findByIds(Collection<Long> userIds);

    /**
     * Updates the editable profile fields on the managed {@link User}; never touches the password.
     * {@code profileImage}/{@code nativeLanguage} may be null (no
     * photo / no native language said yet).
     */
    void update(User user, String name, AppLocale locale, ZoneId timezone,
                Image profileImage, Language nativeLanguage);

    /** Replaces every notification switch of the managed user at once. */
    void updateNotificationPreferences(User user, NotificationPreferences preferences);

    /**
     * Replaces only the profile photo on the managed {@link User}. Every flow that uploads one (the
     * account page, publishing or editing a tutor profile) lands here: a
     * user has a single photo, whatever page they changed it from.
     */
    void updateProfileImage(User user, Image profileImage);

    /** Updates only the password hash on the managed {@link User}. */
    void updatePassword(User user, String passwordHash);

    void enable(User user);

    /** The languages the user is learning; empty if none. */
    List<StudentLanguage> findLanguages(long userId);

    /** Replaces every language the managed user is learning with the given ones; an empty list clears them. */
    void replaceLanguages(User user, List<StudentLanguage> languages);
}
