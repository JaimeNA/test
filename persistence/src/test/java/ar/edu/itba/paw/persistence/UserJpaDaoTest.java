package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class UserJpaDaoTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    @Autowired
    private UserJpaDao userDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    @Test
    void createReturnsTheNewUser() {
        // Arrange
        final String email = "new@test.com";

        // Act
        final User created = userDao.create(email, "Ana", "hashed-pw", "es", User.DEFAULT_TIMEZONE, null);

        // Assert
        assertEquals(email, created.getEmail());
    }

    @Test
    void createStoresThePassword() {
        // Arrange
        final String hashedPassword = "hashed-pw";

        // Act
        final User created = userDao.create("new@test.com", "Ana", hashedPassword, "es", User.DEFAULT_TIMEZONE, null);

        // Assert
        em.flush();
        final String storedPassword = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT password FROM users WHERE user_id = ?", String.class, created.getUserId());
        assertEquals(hashedPassword, storedPassword);
    }

    @Test
    void createReturnsTheGivenTimezone() {
        // Arrange
        final ZoneId signUpZone = MADRID;

        // Act
        final User created = userDao.create("madrid@test.com", "Ana", "hashed-pw", "es", signUpZone, null);

        // Assert
        assertEquals(signUpZone, created.getTimezone());
    }

    /** The zone a visitor signed up in is what the row gets, not the column default. */
    @Test
    void createStoresTheGivenTimezone() {
        // Arrange
        final ZoneId signUpZone = MADRID;

        // Act
        final User created = userDao.create("madrid@test.com", "Ana", "hashed-pw", "es", signUpZone, null);

        // Assert
        em.flush();
        final String storedTimezone = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT timezone FROM users WHERE user_id = ?", String.class, created.getUserId());
        assertEquals(signUpZone.getId(), storedTimezone);
    }

    /**
     * No em.flush() on purpose: the service writes the new user's
     * {@code user_roles} row through JDBC in the same transaction, and a JDBC
     * statement does not trigger a flush.
     */
    @Test
    void createInsertsRowWithoutWaitingForFlush() {
        // Arrange
        final String email = "immediate@test.com";

        // Act
        final User created = userDao.create(email, "Ana", "hashed-pw", "es", User.DEFAULT_TIMEZONE, null);

        // Assert
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "users",
                "user_id = " + created.getUserId()));
    }

    /** The contract the service relies on to answer "try another email". */
    @Test
    void createWithARegisteredEmailThrowsDuplicateKeyException() {
        // Arrange
        final String email = "taken@test.com";
        insertUser(email);

        // Act
        final DuplicateKeyException thrown = assertThrows(DuplicateKeyException.class,
                () -> userDao.create(email, "Ana", "hashed-pw", "es", User.DEFAULT_TIMEZONE, null));

        // Assert
        assertNotNull(thrown);
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "users",
                "email = '" + email + "'"));
    }

    @Test
    void findByEmailReturnsTheMatchingUser() {
        // Arrange
        final long id = insertUser("find@test.com");

        // Act
        final Optional<User> found = userDao.findByEmail("find@test.com");

        // Assert
        assertEquals(id, found.orElseThrow(AssertionError::new).getUserId());
    }

    @Test
    void findByEmailIsEmptyForAnUnknownEmail() {
        // Arrange
        final String unknownEmail = "nobody@test.com";

        // Act
        final Optional<User> found = userDao.findByEmail(unknownEmail);

        // Assert
        assertTrue(found.isEmpty());
    }

    @Test
    void findByIdMapsEveryColumn() {
        // Arrange
        final long imageId = insertImage();
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, password, description, locale, timezone, profile_image_id, "
                + "native_language_code) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                "full@test.com", "Ana", "hash", "Bio", "en", "Europe/Madrid", imageId, "fr");
        final long id = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, "full@test.com");

        // Act
        final Optional<User> found = userDao.findById(id);

        // Assert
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

    /** Every teachable language survives the round trip through its stored code. */
    @ParameterizedTest
    @EnumSource(Language.class)
    void findByIdMapsEveryNativeLanguageCode(final Language language) {
        // Arrange
        final long id = insertUser("native@test.com");
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE users SET native_language_code = ? WHERE user_id = ?", language.getCode(), id);

        // Act
        final Optional<User> found = userDao.findById(id);

        // Assert
        assertEquals(language, found.orElseThrow(AssertionError::new).getNativeLanguage());
    }

    @Test
    void findByIdMapsMissingPhotoAndNativeLanguageAsNull() {
        // Arrange
        final long id = insertUser("plain@test.com");

        // Act
        final Optional<User> found = userDao.findById(id);

        // Assert
        final User user = found.orElseThrow(AssertionError::new);
        assertNull(user.getProfileImageId());
        assertNull(user.getNativeLanguage());
    }

    @Test
    void updateChangesNameLocaleAndTimezone() {
        // Arrange
        final long id = insertUser("update@test.com");

        // Act
        userDao.update(id, "New Name", "en", MADRID, null, null);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT name, locale, timezone FROM users WHERE user_id = ?", id);
        assertEquals("New Name", row.get("name"));
        assertEquals("en", row.get("locale"));
        assertEquals("Europe/Madrid", row.get("timezone"));
    }

    @Test
    void updateChangesProfileImageIdAndNativeLanguage() {
        // Arrange
        final long id = insertUser("photo@test.com");
        final long imageId = insertImage();

        // Act
        userDao.update(id, "New Name", "es", User.DEFAULT_TIMEZONE, imageId, "fr");

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT profile_image_id, native_language_code FROM users WHERE user_id = ?", id);
        assertEquals(imageId, ((Number) row.get("profile_image_id")).longValue());
        assertEquals("fr", row.get("native_language_code"));
    }

    @Test
    void updateProfileImageReplacesOnlyThePhoto() {
        // Arrange
        final long id = insertUser("newphoto@test.com");
        final long oldImageId = insertImage();
        final long newImageId = insertImage();
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE users SET profile_image_id = ?, name = ?, native_language_code = ? WHERE user_id = ?",
                oldImageId, "Keep Me", "fr", id);

        // Act
        userDao.updateProfileImage(id, newImageId);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT profile_image_id, name, native_language_code FROM users WHERE user_id = ?", id);
        assertEquals(newImageId, ((Number) row.get("profile_image_id")).longValue());
        assertEquals("Keep Me", row.get("name"));
        assertEquals("fr", row.get("native_language_code"));
    }

    @Test
    void updateDoesNotTouchThePassword() {
        // Arrange
        final long id = insertUser("keeppass@test.com");
        jdbcTemplate.getJdbcOperations().update("UPDATE users SET password = ? WHERE user_id = ?", "original-hash", id);

        // Act
        userDao.update(id, "New Name", "es", User.DEFAULT_TIMEZONE, null, null);

        // Assert
        em.flush();
        final String password = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT password FROM users WHERE user_id = ?", String.class, id);
        assertEquals("original-hash", password);
    }

    @Test
    void updatePasswordChangesOnlyThePassword() {
        // Arrange
        final long id = insertUser("changepass@test.com");

        // Act
        userDao.updatePassword(id, "new-hashed-pw");

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT password, name FROM users WHERE user_id = ?", id);
        assertEquals("new-hashed-pw", row.get("password"));
        assertEquals("Original Name", row.get("name"));
    }

    @Test
    void enableSetsTheEnabledFlag() {
        // Arrange
        final long id = insertUser("enable@test.com");

        // Act
        userDao.enable(id);

        // Assert
        em.flush();
        final boolean enabled = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT enabled FROM users WHERE user_id = ?", Boolean.class, id);
        assertTrue(enabled);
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
