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
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;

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
        // Arrange
        final User user = em.find(User.class, userId);

        // Act
        roleDao.assign(user, Role.STUDENT);

        // Assert
        em.flush();
        assertEquals(List.of(Role.STUDENT.authority()), storedRoles());
    }

    @Test
    void assignTwiceDoesNotDuplicateTheRow() {
        // Arrange
        insertRole(Role.STUDENT);
        final User user = em.find(User.class, userId);

        // Act
        roleDao.assign(user, Role.STUDENT);

        // Assert
        em.flush();
        assertEquals(List.of(Role.STUDENT.authority()), storedRoles());
    }

    @Test
    void assignASecondRoleKeepsTheFirst() {
        // Arrange
        insertRole(Role.STUDENT);
        final User user = em.find(User.class, userId);

        // Act
        roleDao.assign(user, Role.TUTOR);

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

    @Test
    void findUserIdsByRoleReturnsOnlyUsersWithThatRole() {
        // Arrange
        final long firstAdmin = insertUserWithRole("admin1@test.com", Role.ADMIN);
        final long secondAdmin = insertUserWithRole("admin2@test.com", Role.ADMIN);
        insertUserWithRole("other-student@test.com", Role.STUDENT);

        // Act
        final PageDTO<Long> page = roleDao.findUserIdsByRole(Role.ADMIN, 1, 10);

        // Assert
        assertEquals(List.of(firstAdmin, secondAdmin), page.getItems());
        assertEquals(2, page.getTotalItems());
    }

    @Test
    void findUserIdsByRoleOrdersByUserId() {
        // Arrange
        final long first = insertUserWithRole("a@test.com", Role.ADMIN);
        final long second = insertUserWithRole("b@test.com", Role.ADMIN);
        final long third = insertUserWithRole("c@test.com", Role.ADMIN);
        jdbcTemplate.getJdbcOperations().update("DELETE FROM user_roles WHERE user_id IN (?, ?, ?)",
                first, second, third);
        insertRoleFor(third, Role.ADMIN);
        insertRoleFor(first, Role.ADMIN);
        insertRoleFor(second, Role.ADMIN);

        // Act
        final PageDTO<Long> page = roleDao.findUserIdsByRole(Role.ADMIN, 1, 10);

        // Assert
        assertEquals(List.of(first, second, third), page.getItems());
    }

    @Test
    void findUserIdsByRolePaginates() {
        // Arrange
        insertUserWithRole("a@test.com", Role.ADMIN);
        insertUserWithRole("b@test.com", Role.ADMIN);
        final long last = insertUserWithRole("c@test.com", Role.ADMIN);

        // Act
        final PageDTO<Long> page = roleDao.findUserIdsByRole(Role.ADMIN, 2, 2);

        // Assert
        assertEquals(List.of(last), page.getItems());
        assertEquals(3, page.getTotalItems());
    }

    private long insertUserWithRole(final String email, final Role role) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "Name", "es");
        final long id = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
        insertRoleFor(id, role);
        return id;
    }

    private void insertRoleFor(final long id, final Role role) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO user_roles (user_id, role_id) SELECT ?, role_id FROM roles WHERE role_name = ?",
                id, role.authority());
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
