package ar.edu.itba.paw.persistence.config;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * H7.3: student_languages exists with PK (student_id, language_code), a CEFR
 * check on level, a nullable free-text goal, and cascades when the student
 * (a users row) is deleted — same shape as tutor_languages, but keyed
 * straight off users since a student has no separate profile table.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class StudentLanguagesTableTest {

    /** Standard SQLSTATE for a CHECK constraint violation (same code in HSQLDB and Postgres). */
    private static final String CHECK_VIOLATION = "23513";

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long insertStudent(final String email) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "Student", "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    @Test
    void goalIsNullableAndLevelRoundTrips() {
        // Arrange
        final long studentId = insertStudent("student1@test.com");

        // Act
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO student_languages (student_id, language_code, level) VALUES (?, ?, ?)",
                studentId, "EN", "B2");

        // Assert
        final String goal = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT goal FROM student_languages WHERE student_id = ? AND language_code = ?",
                String.class, studentId, "EN");
        final String level = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT level FROM student_languages WHERE student_id = ? AND language_code = ?",
                String.class, studentId, "EN");
        assertNull(goal);
        assertEquals("B2", level);
    }

    @Test
    void levelOutsideTheCefrScaleIsRejected() {
        // Arrange
        final long studentId = insertStudent("student2@test.com");

        // Act
        final DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class, () ->
                jdbcTemplate.getJdbcOperations().update(
                        "INSERT INTO student_languages (student_id, language_code, level) VALUES (?, ?, ?)",
                        studentId, "EN", "Z9"));

        // Assert
        assertEquals(CHECK_VIOLATION, ((SQLException) thrown.getCause()).getSQLState());
    }

    @Test
    void deletingTheStudentCascadesToTheirLanguages() {
        // Arrange
        final long studentId = insertStudent("student3@test.com");
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO student_languages (student_id, language_code, level, goal) VALUES (?, ?, ?, ?)",
                studentId, "FR", "A1", "Viajar a Francia");

        // Act
        jdbcTemplate.getJdbcOperations().update("DELETE FROM users WHERE user_id = ?", studentId);

        // Assert
        final int remaining = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM student_languages WHERE student_id = ?", Integer.class, studentId);
        assertEquals(0, remaining);
    }
}
