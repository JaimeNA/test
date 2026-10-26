package ar.edu.itba.paw.persistence;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Role;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class RoleJpaDaoTest {

    private static final String EMAIL = "student@test.com";

    @Autowired
    private RoleJpaDao roleDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    private long userId;

    @BeforeEach
    void insertUser() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", EMAIL, "Name", "es");
        userId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, EMAIL);
    }

    @Test
    void findByUserIsEmptyForAUserWithNoRoles() {
        // Arrange: the user from @BeforeEach holds no roles

        // Act
        final Set<Role> roles = roleDao.findByUser(userId);

        // Assert
        assertTrue(roles.isEmpty());
    }

    @Test
    void findByUserReturnsEveryRoleTheUserHolds() {
        // Arrange
        insertRole(Role.STUDENT);
        insertRole(Role.TUTOR);

        // Act
        final Set<Role> roles = roleDao.findByUser(userId);

        // Assert
        assertEquals(EnumSet.of(Role.STUDENT, Role.TUTOR), roles);
    }

    @Test
    void assignGrantsTheRoleToTheUser() {
        // Arrange: the user from @BeforeEach holds no roles

        // Act
        roleDao.assign(userId, Role.STUDENT);

        // Assert
        em.flush();
        assertEquals(List.of(Role.STUDENT.authority()), storedRoles());
    }

    @Test
    void assignTwiceDoesNotDuplicateTheRow() {
        // Arrange
        insertRole(Role.STUDENT);

        // Act
        roleDao.assign(userId, Role.STUDENT);

        // Assert
        em.flush();
        assertEquals(List.of(Role.STUDENT.authority()), storedRoles());
    }

    @Test
    void assignASecondRoleKeepsTheFirst() {
        // Arrange
        insertRole(Role.STUDENT);

        // Act
        roleDao.assign(userId, Role.TUTOR);

        // Assert
        em.flush();
        assertEquals(List.of(Role.STUDENT.authority(), Role.TUTOR.authority()), storedRoles());
    }

    @Test
    void removeRoleFromUser() {
        // Arrange
        insertRole(Role.STUDENT);
        insertRole(Role.TUTOR);

        // Act
        roleDao.remove(userId, Role.TUTOR);

        // Assert
        em.flush();
        assertEquals(List.of(Role.STUDENT.authority()), storedRoles());
    }

    private void insertRole(final Role role) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO user_roles (user_id, role_id) SELECT ?, role_id FROM roles WHERE role_name = ?",
                userId, role.authority());
    }

    private List<String> storedRoles() {
        return jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT r.role_name FROM user_roles ur JOIN roles r ON r.role_id = ur.role_id "
                + "WHERE ur.user_id = ? ORDER BY r.role_name",
                String.class, userId);
    }
}
