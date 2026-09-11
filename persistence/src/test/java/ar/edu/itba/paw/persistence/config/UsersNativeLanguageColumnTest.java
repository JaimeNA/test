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
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)",
                "nolang@test.com", "No Lang", "es");

        final String nativeLanguage = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT native_language_code FROM users WHERE email = ?", String.class, "nolang@test.com");

        assertNull(nativeLanguage);
    }

    @Test
    void aUserCanSetTheirNativeLanguage() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale, native_language_code) VALUES (?, ?, ?, ?)",
                "haslang@test.com", "Has Lang", "es", "EN");

        final String nativeLanguage = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT native_language_code FROM users WHERE email = ?", String.class, "haslang@test.com");

        assertEquals("EN", nativeLanguage);
    }
}
