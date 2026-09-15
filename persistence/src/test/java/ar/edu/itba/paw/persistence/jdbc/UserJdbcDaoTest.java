package ar.edu.itba.paw.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class UserJdbcDaoTest {

    @Autowired
    private UserJdbcDao userDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long insertUser(final String email) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "Original Name", "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    @Test
    void createInsertsAndReturnsTheNewUser() {
        final User created = userDao.create("new@test.com", "Ana", "hashed-pw", "es", User.DEFAULT_TIMEZONE);

        assertEquals("new@test.com", created.getEmail());
        final String storedPassword = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT password FROM users WHERE user_id = ?", String.class, created.getUserId());
        assertEquals("hashed-pw", storedPassword);
    }

    /** The zone a visitor signed up in is what the row gets, not the column default. */
    @Test
    void createStoresTheGivenTimezone() {
        final User created = userDao.create("madrid@test.com", "Ana", "hashed-pw", "es", ZoneId.of("Europe/Madrid"));

        assertEquals(ZoneId.of("Europe/Madrid"), created.getTimezone());
        assertEquals("Europe/Madrid", jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT timezone FROM users WHERE user_id = ?", String.class, created.getUserId()));
    }

    @Test
    void findByEmailReturnsTheMatchingUser() {
        final long id = insertUser("find@test.com");

        final User found = userDao.findByEmail("find@test.com").orElseThrow(AssertionError::new);

        assertEquals(id, found.getUserId());
    }

    @Test
    void findByEmailIsEmptyForAnUnknownEmail() {
        assertTrue(userDao.findByEmail("nobody@test.com").isEmpty());
    }

    @Test
    void updateChangesNameDescriptionLocaleAndTimezone() {
        final long id = insertUser("update@test.com");

        userDao.update(id, "New Name", "New bio", "en", ZoneId.of("Europe/Madrid"), null, null);

        final User updated = userDao.findById(id).orElseThrow(AssertionError::new);
        assertEquals("New Name", updated.getName());
        assertEquals("New bio", updated.getDescription());
        assertEquals("en", updated.getLocale());
        assertEquals(ZoneId.of("Europe/Madrid"), updated.getTimezone());
        assertEquals("Europe/Madrid", jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT timezone FROM users WHERE user_id = ?", String.class, id));
    }

    @Test
    void updateChangesProfileImageIdAndNativeLanguage() {
        final long id = insertUser("photo@test.com");
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO images (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                "image/png", 3, new byte[] {1, 2, 3});
        final long imageId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT image_id FROM images WHERE content_type = ?", Long.class, "image/png");

        userDao.update(id, "New Name", null, "es", User.DEFAULT_TIMEZONE, imageId, "FR");

        final User updated = userDao.findById(id).orElseThrow(AssertionError::new);
        assertEquals(imageId, updated.getProfileImageId());
        assertEquals(Language.FR, updated.getNativeLanguage());
    }

    @Test
    void newUserHasNoProfileImageOrNativeLanguage() {
        final long id = insertUser("plain@test.com");

        final User found = userDao.findById(id).orElseThrow(AssertionError::new);

        assertNull(found.getProfileImageId());
        assertNull(found.getNativeLanguage());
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

        final String password = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT password FROM users WHERE user_id = ?", String.class, id);
        final String name = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT name FROM users WHERE user_id = ?", String.class, id);
        assertEquals("new-hashed-pw", password);
        assertEquals("Original Name", name);
    }
}
