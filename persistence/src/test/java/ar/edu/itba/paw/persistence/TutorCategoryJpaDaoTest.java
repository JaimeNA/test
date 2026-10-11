package ar.edu.itba.paw.persistence;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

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

import ar.edu.itba.paw.model.TutorCategory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class TutorCategoryJpaDaoTest {

    private static final String EMAIL = "ana@example.com";
    private static final String NAME = "Ana Perez";

    @Autowired
    private TutorCategoryJpaDao tutorCategoryDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    private long tutorId;

    @BeforeEach
    void insertOwningProfile() {
        tutorId = insertUser(EMAIL, NAME);
        insertProfile(tutorId);
    }

    @Test
    void createCategoriesInsertsEveryChosenCategory() {
        // Act
        tutorCategoryDao.createCategories(tutorId, EnumSet.of(TutorCategory.LEGAL, TutorCategory.BUSINESS));

        // Assert
        em.flush();
        assertEquals(Arrays.asList("BUSINESS", "LEGAL"), storedCategories());
    }

    @Test
    void createCategoriesInsertsNothingForAnEmptySet() {
        // Act
        tutorCategoryDao.createCategories(tutorId, EnumSet.noneOf(TutorCategory.class));

        // Assert
        em.flush();
        assertTrue(storedCategories().isEmpty());
    }

    @Test
    void updateCategoriesReplacesThePreviousSet() {
        // Arrange
        insertCategory(tutorId, TutorCategory.BUSINESS);
        insertCategory(tutorId, TutorCategory.LEGAL);

        // Act
        tutorCategoryDao.updateCategories(tutorId, EnumSet.of(TutorCategory.HEALTH));

        // Assert
        em.flush();
        assertEquals(Collections.singletonList("HEALTH"), storedCategories());
    }

    @Test
    void updateCategoriesWithAnEmptySetLeavesTheTutorWithNone() {
        // Arrange
        insertCategory(tutorId, TutorCategory.BUSINESS);

        // Act
        tutorCategoryDao.updateCategories(tutorId, EnumSet.noneOf(TutorCategory.class));

        // Assert
        em.flush();
        assertTrue(storedCategories().isEmpty());
    }

    private long insertUser(final String email, final String name) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, name, "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private void insertProfile(final long id) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, minutes_per_class) VALUES (?, ?)", id, 60);
    }

    private void insertCategory(final long id, final TutorCategory category) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_categories (tutor_id, category) VALUES (?, ?)", id, category.name());
    }

    private List<String> storedCategories() {
        return jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT category FROM tutor_categories WHERE tutor_id = ? ORDER BY category", String.class, tutorId);
    }
}
