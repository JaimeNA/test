package ar.edu.itba.paw.persistence.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * H2.1: users.timezone exists, defaults to America/Argentina/Buenos_Aires
 * when not given, and can be overridden.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class UsersTimezoneColumnTest {

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Test
    void newUserDefaultsToBuenosAiresTimezone() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)",
                "notz@test.com", "No TZ", "es");

        final String timezone = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT timezone FROM users WHERE email = ?", String.class, "notz@test.com");

        assertEquals("America/Argentina/Buenos_Aires", timezone);
    }

    @Test
    void aUserCanOverrideTheirTimezone() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale, timezone) VALUES (?, ?, ?, ?)",
                "madrid@test.com", "Madrid User", "es", "Europe/Madrid");

        final String timezone = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT timezone FROM users WHERE email = ?", String.class, "madrid@test.com");

        assertEquals("Europe/Madrid", timezone);
    }
}
