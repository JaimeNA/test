package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class UserJdbcDaoTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    @Autowired
    private UserJdbcDao userDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Test
    void createInsertsAndReturnsTheNewUser() {
        final User created = userDao.create("new@test.com", "Ana", "hashed-pw", "es", User.DEFAULT_TIMEZONE, null);

        assertEquals("new@test.com", created.getEmail());
        final String storedPassword = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT password FROM users WHERE user_id = ?", String.class, created.getUserId());
        assertEquals("hashed-pw", storedPassword);
    }

    /** The zone a visitor signed up in is what the row gets, not the column default. */
    @Test
    void createStoresTheGivenTimezone() {
        final User created = userDao.create("madrid@test.com", "Ana", "hashed-pw", "es", MADRID, null);

        assertEquals(MADRID, created.getTimezone());
        assertEquals("Europe/Madrid", jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT timezone FROM users WHERE user_id = ?", String.class, created.getUserId()));
    }

    @Test
    void findByEmailReturnsTheMatchingUser() {
        final long id = insertUser("find@test.com");

        final Optional<User> found = userDao.findByEmail("find@test.com");

        assertEquals(id, found.orElseThrow(AssertionError::new).getUserId());
    }

    @Test
    void findByEmailIsEmptyForAnUnknownEmail() {
        final Optional<User> found = userDao.findByEmail("nobody@test.com");

        assertTrue(found.isEmpty());
    }

    @Test
    void findByIdMapsEveryColumn() {
        final long imageId = insertImage();
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, password, description, locale, timezone, profile_image_id, "
                + "native_language_code) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                "full@test.com", "Ana", "hash", "Bio", "en", "Europe/Madrid", imageId, "fr");
        final long id = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, "full@test.com");

        final Optional<User> found = userDao.findById(id);

        final User user = found.orElseThrow(AssertionError::new);
        assertEquals("full@test.com", user.getEmail());
        assertEquals("Ana", user.getName());
        assertEquals("hash", user.getPassword());
        assertEquals("Bio", user.getDescription());
        assertEquals("en", user.getLocale());
        assertEquals(MADRID, user.getTimezone());
        assertEquals(imageId, user.getProfileImageId());
        assertEquals(Language.FR, user.getNativeLanguage());
    }

    @Test
    void findByIdMapsMissingPhotoAndNativeLanguageAsNull() {
        final long id = insertUser("plain@test.com");

        final Optional<User> found = userDao.findById(id);

        final User user = found.orElseThrow(AssertionError::new);
        assertNull(user.getProfileImageId());
        assertNull(user.getNativeLanguage());
    }

    @Test
    void updateChangesNameDescriptionLocaleAndTimezone() {
        final long id = insertUser("update@test.com");

        userDao.update(id, "New Name", "New bio", "en", MADRID, null, null);

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT name, description, locale, timezone FROM users WHERE user_id = ?", id);
        assertEquals("New Name", row.get("name"));
        assertEquals("New bio", row.get("description"));
        assertEquals("en", row.get("locale"));
        assertEquals("Europe/Madrid", row.get("timezone"));
    }

    @Test
    void updateChangesProfileImageIdAndNativeLanguage() {
        final long id = insertUser("photo@test.com");
        final long imageId = insertImage();

        userDao.update(id, "New Name", null, "es", User.DEFAULT_TIMEZONE, imageId, "fr");

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT profile_image_id, native_language_code FROM users WHERE user_id = ?", id);
        assertEquals(imageId, ((Number) row.get("profile_image_id")).longValue());
        assertEquals("fr", row.get("native_language_code"));
    }

    @Test
    void updateProfileImageReplacesOnlyThePhoto() {
        final long id = insertUser("newphoto@test.com");
        final long oldImageId = insertImage();
        final long newImageId = insertImage();
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE users SET profile_image_id = ?, name = ?, native_language_code = ? WHERE user_id = ?",
                oldImageId, "Keep Me", "fr", id);

        userDao.updateProfileImage(id, newImageId);

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT profile_image_id, name, native_language_code FROM users WHERE user_id = ?", id);
        assertEquals(newImageId, ((Number) row.get("profile_image_id")).longValue());
        assertEquals("Keep Me", row.get("name"));
        assertEquals("fr", row.get("native_language_code"));
    }

    @Test
    void updateDoesNotTouchThePassword() {
        final long id = insertUser("keeppass@test.com");
        jdbcTemplate.getJdbcOperations().update("UPDATE users SET password = ? WHERE user_id = ?", "original-hash", id);

        userDao.update(id, "New Name", null, "es", User.DEFAULT_TIMEZONE, null, null);

        final String password = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT password FROM users WHERE user_id = ?", String.class, id);
        assertEquals("original-hash", password);
    }

    @Test
    void updatePasswordChangesOnlyThePassword() {
        final long id = insertUser("changepass@test.com");

        userDao.updatePassword(id, "new-hashed-pw");

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT password, name FROM users WHERE user_id = ?", id);
        assertEquals("new-hashed-pw", row.get("password"));
        assertEquals("Original Name", row.get("name"));
    }

    private long insertUser(final String email) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "Original Name", "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private long insertImage() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO images (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                "image/png", 3, new byte[] {1, 2, 3});
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(image_id) FROM images", Long.class);
    }
}
