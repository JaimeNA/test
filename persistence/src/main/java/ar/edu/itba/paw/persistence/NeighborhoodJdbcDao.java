package ar.edu.itba.paw.persistence;

import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Neighborhood;

/**
 * Sole reader of the {@code neighborhoods} catalog. The table is seeded by
 * {@code schema.sql} and has no writer.
 */
@Repository
public class NeighborhoodJdbcDao implements NeighborhoodDao {

    private static final RowMapper<Neighborhood> ROW_MAPPER = (rs, rowNum) ->
            new Neighborhood(rs.getLong("neighborhood_id"), rs.getString("name"));

    private static final String SELECT_ALL =
            "SELECT neighborhood_id, name FROM neighborhoods ORDER BY name";

    private static final String SELECT_BY_ID =
            "SELECT neighborhood_id, name FROM neighborhoods WHERE neighborhood_id = :id";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public NeighborhoodJdbcDao(final DataSource dataSource) {
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public List<Neighborhood> findAll() {
        return jdbcTemplate.query(SELECT_ALL, ROW_MAPPER);
    }

    @Override
    public Optional<Neighborhood> findById(final long id) {
        return jdbcTemplate.query(SELECT_BY_ID, new MapSqlParameterSource("id", id), ROW_MAPPER)
                .stream()
                .findFirst();
    }
}
