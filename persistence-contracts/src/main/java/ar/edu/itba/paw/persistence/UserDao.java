package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.Optional;

import ar.edu.itba.paw.model.User;

/** Owner of the {@code users} table. */
public interface UserDao {

    /**
     * Registers a user. The email is unique: if it already exists the insert
     * fails with {@code DuplicateKeyException} instead of querying first
     * (avoids the "look up, then insert" TOCTOU).
     */
    User create(String email, String name, String password, String locale);

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    /**
     * Updates the editable profile fields; never touches the password.
     * {@code profileImageId}/{@code nativeLanguageCode} may be null (no
     * photo / no native language said yet).
     */
    void update(long userId, String name, String description, String locale, ZoneId timezone,
                Long profileImageId, String nativeLanguageCode);

    /** Updates only the password hash. */
    void updatePassword(long userId, String passwordHash);
}
