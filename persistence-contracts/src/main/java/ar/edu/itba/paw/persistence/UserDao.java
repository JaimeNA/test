package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.Optional;

import ar.edu.itba.paw.model.User;

/** Owner of the {@code users} table. */
public interface UserDao {

    /**
     * Registers a user in the given locale and time zone, already pointing at
     * its profile photo ({@code profileImageId} may be null: no photo yet).
     * The email is unique: if it already exists the insert fails with
     * {@code DuplicateKeyException} instead of querying first (avoids the
     * "look up, then insert" TOCTOU).
     */
    User create(String email, String name, String password, String locale, ZoneId timezone, Long profileImageId);

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    /**
     * Updates the editable profile fields; never touches the password.
     * {@code profileImageId}/{@code nativeLanguageCode} may be null (no
     * photo / no native language said yet).
     */
    void update(long userId, String name, String locale, ZoneId timezone,
                Long profileImageId, String nativeLanguageCode);

    /**
     * Replaces only the profile photo. Every flow that uploads one (the
     * account page, publishing or editing a tutor profile) lands here: a
     * user has a single photo, whatever page they changed it from.
     */
    void updateProfileImage(long userId, long profileImageId);

    /** Updates only the password hash. */
    void updatePassword(long userId, String passwordHash);

    void enable(final long userId);
}
