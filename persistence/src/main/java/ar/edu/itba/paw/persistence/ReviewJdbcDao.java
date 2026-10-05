package ar.edu.itba.paw.persistence;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.RatingSummary;
import ar.edu.itba.paw.model.Review;

@Repository
public class ReviewJdbcDao implements ReviewDao {

    private static final String INSERT =
            "INSERT INTO reviews (tutor_id, student_id, rating, comment, created_at, updated_at) "
            + "VALUES (:tutorId, :studentId, :rating, :comment, :now, :now)";

    private static final String UPDATE =
            "UPDATE reviews SET rating = :rating, comment = :comment, updated_at = :now "
            + "WHERE tutor_id = :tutorId AND student_id = :studentId";

    // "r." prefix on every review column: joined against "users" under a
    // second alias, same disambiguation reason as ReservationJdbcDao.
    private static final String SELECT_COLUMNS =
            "r.review_id AS review_id, r.tutor_id AS tutor_id, r.student_id AS student_id, "
            + "s.name AS author_name, r.rating AS rating, r.comment AS comment, "
            + "r.created_at AS created_at, r.updated_at AS updated_at";

    private static final String FROM_JOIN = " FROM reviews r JOIN users s ON s.user_id = r.student_id";

    private static final String SELECT_BY_TUTOR_AND_STUDENT =
            "SELECT " + SELECT_COLUMNS + FROM_JOIN + " WHERE r.tutor_id = :tutorId AND r.student_id = :studentId";

    private static final String SELECT_IDS_BY_TUTOR =
            "SELECT review_id FROM reviews WHERE tutor_id = :tutorId ORDER BY updated_at DESC LIMIT :limit OFFSET :offset";

    private static final String SELECT_BY_IDS =
            "SELECT " + SELECT_COLUMNS + FROM_JOIN + " WHERE r.review_id IN (:ids)";

    private static final String COUNT_BY_TUTOR = "SELECT COUNT(*) FROM reviews WHERE tutor_id = :tutorId";

    // CAST to a NUMERIC with an explicit scale before AVG: HSQLDB's default
    // AVG over a SMALLINT column truncates to an integer (sql.avg_scale=0),
    // and a bare CAST(... AS NUMERIC) inherits that same zero scale. Postgres
    // already returns a proper NUMERIC either way. Naming the scale keeps the
    // fractional part on both databases.
    private static final String SELECT_SUMMARIES =
            "SELECT tutor_id, AVG(CAST(rating AS NUMERIC(10,2))) AS avg_rating, COUNT(*) AS review_count "
            + "FROM reviews WHERE tutor_id IN (:tutorIds) GROUP BY tutor_id";

    private static final RowMapper<Review> ROW_MAPPER = (rs, rowNum) -> new Review(
            rs.getLong("review_id"),
            rs.getLong("tutor_id"),
            rs.getLong("student_id"),
            rs.getString("author_name"),
            rs.getInt("rating"),
            rs.getString("comment"),
            offsetOf(rs.getTimestamp("created_at")),
            offsetOf(rs.getTimestamp("updated_at")));

    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public ReviewJdbcDao(final DataSource dataSource) {
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public void create(final long tutorId, final long studentId, final int rating, final String comment) {
        jdbcTemplate.update(INSERT, new MapSqlParameterSource()
                .addValue("tutorId", tutorId)
                .addValue("studentId", studentId)
                .addValue("rating", rating)
                .addValue("comment", comment)
                .addValue("now", Timestamp.from(OffsetDateTime.now().toInstant())));
    }

    @Override
    public void update(final long tutorId, final long studentId, final int rating, final String comment) {
        jdbcTemplate.update(UPDATE, new MapSqlParameterSource()
                .addValue("tutorId", tutorId)
                .addValue("studentId", studentId)
                .addValue("rating", rating)
                .addValue("comment", comment)
                .addValue("now", Timestamp.from(OffsetDateTime.now().toInstant())));
    }

    @Override
    public Optional<Review> findByTutorAndStudent(final long tutorId, final long studentId) {
        return jdbcTemplate.query(SELECT_BY_TUTOR_AND_STUDENT, new MapSqlParameterSource()
                        .addValue("tutorId", tutorId)
                        .addValue("studentId", studentId), ROW_MAPPER)
                .stream()
                .findFirst();
    }

    @Override
    public List<Review> findByTutor(final long tutorId, final int page, final int pageSize) {
        // 1 + 1 queries: ids page first, then the full rows for those ids.
        final List<Long> ids = jdbcTemplate.query(SELECT_IDS_BY_TUTOR, new MapSqlParameterSource()
                        .addValue("tutorId", tutorId)
                        .addValue("limit", pageSize)
                        .addValue("offset", (long) (page - 1) * pageSize),
                (rs, rowNum) -> rs.getLong("review_id"));

        if (ids.isEmpty()) {
            return Collections.emptyList();
        }

        final List<Review> reviews = jdbcTemplate.query(
                SELECT_BY_IDS, new MapSqlParameterSource("ids", ids), ROW_MAPPER);
        final Map<Long, Review> byId = reviews.stream()
                .collect(Collectors.toMap(Review::getReviewId, review -> review));

        return ids.stream().map(byId::get).collect(Collectors.toList());
    }

    @Override
    public int countByTutor(final long tutorId) {
        return jdbcTemplate.queryForObject(
                COUNT_BY_TUTOR, new MapSqlParameterSource("tutorId", tutorId), Integer.class);
    }

    @Override
    public Map<Long, RatingSummary> getSummaries(final List<Long> tutorIds) {
        if (tutorIds.isEmpty()) {
            return Collections.emptyMap();
        }

        final Map<Long, RatingSummary> summaries = new HashMap<>();
        jdbcTemplate.query(SELECT_SUMMARIES, new MapSqlParameterSource("tutorIds", tutorIds), rs -> {
            summaries.put(rs.getLong("tutor_id"),
                    new RatingSummary(rs.getBigDecimal("avg_rating"), rs.getInt("review_count")));
        });
        return summaries;
    }

    private static OffsetDateTime offsetOf(final Timestamp timestamp) {
        return timestamp.toInstant().atOffset(ZoneOffset.UTC);
    }
}
