package ar.edu.itba.paw.persistence;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageContent;

@Repository
public class ImageJdbcDao implements ImageDao {

    private static final String TABLE = "images";
    private static final String ID_COLUMN = "image_id";

    private static final String SELECT_BY_ID =
            "SELECT image_id, bytes, content_type FROM images WHERE image_id = :imageId";
    private static final String DELETE_BY_ID =
            "DELETE FROM images WHERE image_id = :imageId";

    private static final RowMapper<Image> ROW_MAPPER = (rs, rowNum) ->
            new Image(rs.getLong("image_id"), rs.getBytes("bytes"), rs.getString("content_type"));

    private final SimpleJdbcInsert insert;
    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public ImageJdbcDao(final DataSource dataSource) {
        this.insert = new SimpleJdbcInsert(dataSource)
                .withTableName(TABLE)
                .usingGeneratedKeyColumns(ID_COLUMN);
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public Image create(final ImageContent content) {
        final byte[] bytes = content.getBytes();
        final Map<String, Object> values = new HashMap<>();
        values.put("content_type", content.getContentType());
        values.put("size_bytes", bytes.length);
        values.put("bytes", bytes);
        values.put("created_at", Timestamp.from(OffsetDateTime.now().toInstant()));

        final long imageId = insert.executeAndReturnKey(values).longValue();

        return new Image(imageId, bytes, content.getContentType());
    }

    @Override
    public Optional<Image> findById(final long imageId) {
        return jdbcTemplate.query(SELECT_BY_ID, new MapSqlParameterSource("imageId", imageId), ROW_MAPPER)
                .stream()
                .findFirst();
    }

    @Override
    public void delete(final long imageId) {
        jdbcTemplate.update(DELETE_BY_ID, new MapSqlParameterSource("imageId", imageId));
    }
}
