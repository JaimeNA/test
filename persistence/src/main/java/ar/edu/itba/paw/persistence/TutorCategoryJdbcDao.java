package ar.edu.itba.paw.persistence;

import java.util.Set;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.TutorCategory;

@Repository
public class TutorCategoryJdbcDao implements TutorCategoryDao {

    private static final String INSERT_CATEGORY =
            "INSERT INTO tutor_categories (tutor_id, category) VALUES (:tutorId, :category)";

    private static final String DELETE_CATEGORIES = "DELETE FROM tutor_categories WHERE tutor_id = :tutorId";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public TutorCategoryJdbcDao(final DataSource dataSource) {
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public void createCategories(final long tutorId, final Set<TutorCategory> categories) {
        if (categories.isEmpty()) {
            return;
        }

        final SqlParameterSource[] batch = categories.stream()
                .map(category -> new MapSqlParameterSource()
                        .addValue("tutorId", tutorId)
                        .addValue("category", category.name()))
                .toArray(SqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(INSERT_CATEGORY, batch);
    }

    @Override
    public void updateCategories(final long tutorId, final Set<TutorCategory> categories) {
        jdbcTemplate.update(DELETE_CATEGORIES, new MapSqlParameterSource("tutorId", tutorId));
        createCategories(tutorId, categories);
    }
}
