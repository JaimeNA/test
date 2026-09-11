package ar.edu.itba.paw.persistence;

import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;

@Repository
public class StudentLanguageJdbcDao implements StudentLanguageDao {

    private static final String SELECT_BY_STUDENT =
            "SELECT student_id, language_code, level, goal FROM student_languages WHERE student_id = :studentId";

    private static final String DELETE_BY_STUDENT =
            "DELETE FROM student_languages WHERE student_id = :studentId";

    private static final String INSERT =
            "INSERT INTO student_languages (student_id, language_code, level, goal) "
            + "VALUES (:studentId, :languageCode, :level, :goal)";

    private static final RowMapper<StudentLanguage> ROW_MAPPER = (rs, rowNum) -> new StudentLanguage(
            rs.getLong("student_id"),
            Language.fromCode(rs.getString("language_code")),
            ProficiencyLevel.valueOf(rs.getString("level")),
            rs.getString("goal"));

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public StudentLanguageJdbcDao(final DataSource dataSource) {
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public List<StudentLanguage> findByStudentId(final long studentId) {
        return jdbcTemplate.query(SELECT_BY_STUDENT, new MapSqlParameterSource("studentId", studentId), ROW_MAPPER);
    }

    @Override
    public void replaceAll(final long studentId, final List<StudentLanguage> languages) {
        jdbcTemplate.update(DELETE_BY_STUDENT, new MapSqlParameterSource("studentId", studentId));

        if (languages.isEmpty()) {
            return;
        }

        final SqlParameterSource[] batch = languages.stream()
                .map(language -> new MapSqlParameterSource()
                        .addValue("studentId", studentId)
                        .addValue("languageCode", language.getLanguage().getCode())
                        .addValue("level", language.getLevel().name())
                        .addValue("goal", language.getGoal()))
                .toArray(SqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(INSERT, batch);
    }
}
