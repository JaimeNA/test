package ar.edu.itba.paw.persistence;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class RoleJdbcDaoTest {

    @Autowired
    private RoleJdbcDao roleDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long createUser(final String email) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "Name", "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    @Test
    void findByUserIsEmptyForUserWithNoRoles() {
        final long userId = createUser("norole@test.com");

        assertTrue(roleDao.findByUser(userId).isEmpty());
    }

    @Test
    void assignGrantsTheRoleToTheUser() {
        final long userId = createUser("student@test.com");

        roleDao.assign(userId, "ROLE_STUDENT");

        final List<String> roles = roleDao.findByUser(userId);
        assertEquals(1, roles.size());
        assertEquals("ROLE_STUDENT", roles.get(0));
    }

    @Test
    void assignTwiceDoesNotDuplicateTheRow() {
        final long userId = createUser("twice@test.com");

        roleDao.assign(userId, "ROLE_STUDENT");
        roleDao.assign(userId, "ROLE_STUDENT");

        final Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_roles WHERE user_id = :userId",
                new MapSqlParameterSource("userId", userId),
                Integer.class);
        assertEquals(1, count);
    }

    @Test
    void aUserCanHoldBothRoles() {
        final long userId = createUser("both@test.com");

        roleDao.assign(userId, "ROLE_STUDENT");
        roleDao.assign(userId, "ROLE_TUTOR");

        final List<String> roles = roleDao.findByUser(userId);
        assertEquals(2, roles.size());
        assertTrue(roles.containsAll(List.of("ROLE_STUDENT", "ROLE_TUTOR")));
    }
}
