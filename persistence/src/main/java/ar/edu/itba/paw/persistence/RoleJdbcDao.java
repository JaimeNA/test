package ar.edu.itba.paw.persistence;

import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Sole owner of {@code roles} and {@code user_roles}: reads and writes the
 * bridge table.
 */
@Repository
public class RoleJdbcDao implements RoleDao {

    private static final String SELECT_BY_USER =
            "SELECT r.role_name FROM roles r "
                    + "JOIN user_roles ur ON ur.role_id = r.role_id "
                    + "WHERE ur.user_id = :userId";

    // No ON CONFLICT: HSQLDB (used in tests, sql.syntax_pgs=true) doesn't
    // support it even in Postgres syntax mode. WHERE NOT EXISTS is idempotent
    // in both engines, same pattern as the catalog seeds in schema.sql.
    private static final String ASSIGN =
            "INSERT INTO user_roles (user_id, role_id) "
                    + "SELECT :userId, r.role_id FROM roles r "
                    + "WHERE r.role_name = :roleName "
                    + "AND NOT EXISTS ("
                    + "  SELECT 1 FROM user_roles ur "
                    + "  WHERE ur.user_id = :userId AND ur.role_id = r.role_id"
                    + ")";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public RoleJdbcDao(final DataSource dataSource) {
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public List<String> findByUser(final long userId) {
        return jdbcTemplate.queryForList(
                SELECT_BY_USER, new MapSqlParameterSource("userId", userId), String.class);
    }

    @Override
    public void assign(final long userId, final String roleName) {
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("userId", userId)
                .addValue("roleName", roleName);
        jdbcTemplate.update(ASSIGN, params);
    }
}
