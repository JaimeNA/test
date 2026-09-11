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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El setup y las verificaciones van por SQL directo: un test tiene un solo
 * motivo de fallo, asi que no se usan metodos del propio DAO para armarlo
 * (CLAUDE.md, Tests > Persistencia).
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
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", EMAIL, "Student", "es");
        studentId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, EMAIL);
    }

    @Test
    void findByStudentIdIsEmptyForAStudentWithNoLanguages() {
        assertTrue(studentLanguageDao.findByStudentId(studentId).isEmpty());
    }

    @Test
    void replaceAllInsertsEveryLanguageGiven() {
        studentLanguageDao.replaceAll(studentId, List.of(
                new StudentLanguage(studentId, Language.EN, ProficiencyLevel.B2, "Trabajo remoto"),
                new StudentLanguage(studentId, Language.FR, ProficiencyLevel.A1, null)));

        final List<Map<String, Object>> rows = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT language_code, level, goal FROM student_languages WHERE student_id = ? ORDER BY language_code",
                studentId);

        assertEquals(2, rows.size());
        assertEquals("en", rows.get(0).get("language_code"));
        assertEquals("B2", rows.get(0).get("level"));
        assertEquals("Trabajo remoto", rows.get(0).get("goal"));
        assertEquals("fr", rows.get(1).get("language_code"));
        assertEquals(null, rows.get(1).get("goal"));
    }

    @Test
    void replaceAllAtomicallyDropsLanguagesNoLongerInTheList() {
        studentLanguageDao.replaceAll(studentId, List.of(
                new StudentLanguage(studentId, Language.EN, ProficiencyLevel.B2, null),
                new StudentLanguage(studentId, Language.FR, ProficiencyLevel.A1, null)));

        studentLanguageDao.replaceAll(studentId, List.of(
                new StudentLanguage(studentId, Language.DE, ProficiencyLevel.C1, "Mudarme a Berlin")));

        final List<StudentLanguage> languages = studentLanguageDao.findByStudentId(studentId);
        assertEquals(1, languages.size());
        assertEquals(Language.DE, languages.get(0).getLanguage());
        assertEquals(ProficiencyLevel.C1, languages.get(0).getLevel());
        assertEquals("Mudarme a Berlin", languages.get(0).getGoal());
    }

    @Test
    void replaceAllWithAnEmptyListClearsEveryLanguage() {
        studentLanguageDao.replaceAll(studentId, List.of(
                new StudentLanguage(studentId, Language.EN, ProficiencyLevel.B2, null)));

        studentLanguageDao.replaceAll(studentId, List.of());

        assertTrue(studentLanguageDao.findByStudentId(studentId).isEmpty());
    }

    @Test
    void replaceAllNeverTouchesAnotherStudentsLanguages() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", "other@example.com", "Other", "es");
        final long otherStudentId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, "other@example.com");
        studentLanguageDao.replaceAll(otherStudentId, List.of(
                new StudentLanguage(otherStudentId, Language.IT, ProficiencyLevel.A2, null)));

        studentLanguageDao.replaceAll(studentId, List.of(
                new StudentLanguage(studentId, Language.EN, ProficiencyLevel.B2, null)));

        assertEquals(1, studentLanguageDao.findByStudentId(otherStudentId).size());
        assertEquals(Language.IT, studentLanguageDao.findByStudentId(otherStudentId).get(0).getLanguage());
    }
}
