package ar.edu.itba.paw.persistence.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * H7.2: users.native_language_code exists, is nullable (most existing users
 * never said a native language), has no FK (same pattern as
 * tutor_languages.language_code: the enum Language is validated in the
 * service, not the database), and can be set.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class UsersNativeLanguageColumnTest {

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Test
    void newUserHasNoNativeLanguageByDefault() {
        // Arrange
        final String email = "nolang@test.com";

        // Act
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "No Lang", "es");

        // Assert
        final String nativeLanguage = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT native_language_code FROM users WHERE email = ?", String.class, email);
        assertNull(nativeLanguage);
    }

    @Test
    void aUserCanSetTheirNativeLanguage() {
        // Arrange
        final String email = "haslang@test.com";

        // Act
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale, native_language_code) VALUES (?, ?, ?, ?)",
                email, "Has Lang", "es", "EN");

        // Assert
        final String nativeLanguage = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT native_language_code FROM users WHERE email = ?", String.class, email);
        assertEquals("EN", nativeLanguage);
    }
}
