package ar.edu.itba.paw.persistence;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;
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
class StudentLanguageJdbcDaoTest {

    private static final String EMAIL = "student@example.com";

    @Autowired
    private StudentLanguageJdbcDao studentLanguageDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long studentId;

    @BeforeEach
    void insertOwningStudent() {
        studentId = insertUser(EMAIL);
    }

    @Test
    void findByStudentIdIsEmptyForAStudentWithNoLanguages() {
        // Arrange: the student from @BeforeEach has no languages

        // Act
        final List<StudentLanguage> languages = studentLanguageDao.findByStudentId(studentId);

        // Assert
        assertTrue(languages.isEmpty());
    }

    @Test
    void findByStudentIdMapsLanguageLevelAndGoal() {
        // Arrange
        insertLanguage(studentId, "en", "B2", "Trabajo remoto");

        // Act
        final List<StudentLanguage> languages = studentLanguageDao.findByStudentId(studentId);

        // Assert
        assertEquals(1, languages.size());
        assertEquals(studentId, languages.get(0).getStudentId());
        assertEquals(Language.EN, languages.get(0).getLanguage());
        assertEquals(ProficiencyLevel.B2, languages.get(0).getLevel());
        assertEquals("Trabajo remoto", languages.get(0).getGoal());
    }

    @Test
    void replaceAllInsertsEveryLanguageGiven() {
        // Arrange
        final List<StudentLanguage> languages = List.of(
                new StudentLanguage(studentId, Language.EN, ProficiencyLevel.B2, "Trabajo remoto"),
                new StudentLanguage(studentId, Language.FR, ProficiencyLevel.A1, null));

        // Act
        studentLanguageDao.replaceAll(studentId, languages);

        // Assert
        final List<Map<String, Object>> rows = storedLanguages(studentId);
        assertEquals(2, rows.size());
        assertEquals("en", rows.get(0).get("language_code"));
        assertEquals("B2", rows.get(0).get("level"));
        assertEquals("Trabajo remoto", rows.get(0).get("goal"));
        assertEquals("fr", rows.get(1).get("language_code"));
        assertNull(rows.get(1).get("goal"));
    }

    @Test
    void replaceAllDropsLanguagesNoLongerInTheList() {
        // Arrange
        insertLanguage(studentId, "en", "B2", null);
        insertLanguage(studentId, "fr", "A1", null);

        // Act
        studentLanguageDao.replaceAll(studentId, List.of(
                new StudentLanguage(studentId, Language.DE, ProficiencyLevel.C1, "Mudarme a Berlin")));

        // Assert
        final List<Map<String, Object>> rows = storedLanguages(studentId);
        assertEquals(1, rows.size());
        assertEquals("de", rows.get(0).get("language_code"));
        assertEquals("C1", rows.get(0).get("level"));
        assertEquals("Mudarme a Berlin", rows.get(0).get("goal"));
    }

    @Test
    void replaceAllWithAnEmptyListClearsEveryLanguage() {
        // Arrange
        insertLanguage(studentId, "en", "B2", null);

        // Act
        studentLanguageDao.replaceAll(studentId, List.of());

        // Assert
        assertTrue(storedLanguages(studentId).isEmpty());
    }

    @Test
    void replaceAllNeverTouchesAnotherStudentsLanguages() {
        // Arrange
        final long otherStudentId = insertUser("other@example.com");
        insertLanguage(otherStudentId, "it", "A2", null);

        // Act
        studentLanguageDao.replaceAll(studentId, List.of(
                new StudentLanguage(studentId, Language.EN, ProficiencyLevel.B2, null)));

        // Assert
        final List<Map<String, Object>> otherRows = storedLanguages(otherStudentId);
        assertEquals(1, otherRows.size());
        assertEquals("it", otherRows.get(0).get("language_code"));
    }

    private long insertUser(final String email) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "Student", "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private void insertLanguage(final long ownerId, final String languageCode, final String level,
                                final String goal) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO student_languages (student_id, language_code, level, goal) VALUES (?, ?, ?, ?)",
                ownerId, languageCode, level, goal);
    }

    private List<Map<String, Object>> storedLanguages(final long ownerId) {
        return jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT language_code, level, goal FROM student_languages WHERE student_id = ? ORDER BY language_code",
                ownerId);
    }
}
