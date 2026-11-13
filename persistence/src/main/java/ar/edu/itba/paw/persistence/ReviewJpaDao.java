package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.OffsetDateTimeType;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.dto.RatingSummaryDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;

/**
 * {@code findByTutorAndStudent} and {@code findByTutor} stay native SQL: both
 * join {@code users} to fill {@code authorName}, a {@code @Transient} field
 * (see {@link Review}). {@code findByTutor}'s join is 1-to-1 (one review, one
 * author), so a single LIMIT/OFFSET query already pages entities — the
 * JDBC version's "ids page, then full rows" 1 + 1 was unnecessary for that
 * shape (see AGENTS.md's pagination rules) and is dropped here. Everything
 * else is plain JPQL, as in {@code TokenJpaDao}.
 */
@Repository
public class ReviewJpaDao implements ReviewDao {

    // "r." prefix on every review column: joined against "users" under a
    // second alias, same disambiguation reason as ReservationJpaDao.
    private static final String SELECT_COLUMNS =
            "r.review_id AS review_id, r.tutor_id AS tutor_id, r.student_id AS student_id, "
            + "s.name AS author_name, r.rating AS rating, r.comment AS comment, "
            + "r.created_at AS created_at, r.updated_at AS updated_at";

    private static final String FROM_JOIN = " FROM reviews r JOIN users s ON s.user_id = r.student_id";

    private static final String SELECT_BY_TUTOR_AND_STUDENT =
            "SELECT " + SELECT_COLUMNS + FROM_JOIN + " WHERE r.tutor_id = :tutorId AND r.student_id = :studentId";

    // Single query, not 1 + 1 (see class Javadoc): the join is 1-to-1, so
    // LIMIT/OFFSET already pages reviews, not rows. review_id DESC is the
    // tiebreaker AGENTS.md requires under LIMIT/OFFSET (updated_at alone can
    // tie between two reviews edited in the same instant).
    private static final String SELECT_BY_TUTOR =
            "SELECT " + SELECT_COLUMNS + FROM_JOIN + " WHERE r.tutor_id = :tutorId "
            + "ORDER BY r.updated_at DESC, r.review_id DESC LIMIT :limit OFFSET :offset";

    // CAST to a NUMERIC with an explicit scale before AVG: HSQLDB's default
    // AVG over a SMALLINT column truncates to an integer (sql.avg_scale=0),
    // and a bare CAST(... AS NUMERIC) inherits that same zero scale. Postgres
    // already returns a proper NUMERIC either way. Naming the scale keeps the
    // fractional part on both databases.
    private static final String SELECT_SUMMARIES =
            "SELECT tutor_id, AVG(CAST(rating AS NUMERIC(10,2))) AS avg_rating, COUNT(*) AS review_count "
            + "FROM reviews WHERE tutor_id IN (:tutorIds) GROUP BY tutor_id";

    @PersistenceContext
    private EntityManager em;

    @Override
    public void create(final long tutorId, final long studentId,
                   final int rating, final String comment) {
        final Tutor tutor = em.getReference(Tutor.class, tutorId);
        final User student = em.getReference(User.class, studentId);

        em.persist(new Review(tutor, student, rating, comment));
    }

    @Override
    public void update(final long tutorId, final long studentId, final int rating, final String comment) {
        findManaged(tutorId, studentId).ifPresent(review -> review.edit(rating, comment));
    }

    private Optional<Review> findManaged(final long tutorId, final long studentId) {
        return em.createQuery(
                "SELECT r FROM Review r " +
                "WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId",
                Review.class)
                .setParameter("tutorId", tutorId)
                .setParameter("studentId", studentId)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public Optional<Review> findByTutorAndStudent(final long tutorId, final long studentId) {
        return rows(scalarQuery(SELECT_BY_TUTOR_AND_STUDENT)
                .setParameter("tutorId", tutorId)
                .setParameter("studentId", studentId))
                .stream().findFirst();
    }

    @Override
    public Optional<Review> findById(long reviewId) {
        return Optional.ofNullable(em.find(Review.class, reviewId));
    }
    
    @Override
    public List<Review> findByIds(final Collection<Long> reviewIds) {
        if (reviewIds.isEmpty()) {
            return List.of();
        }
        return em.createQuery("""
                    SELECT DISTINCT r FROM Review r
                    JOIN FETCH r.tutor t
                    JOIN FETCH t.user
                    JOIN FETCH r.student
                    WHERE r.reviewId IN :ids
                    """, Review.class)
                .setParameter("ids", reviewIds)
                .getResultList();
    }

    @Override
    public PageDTO<Review> findByTutor(final long tutorId, final int page, final int pageSize) {
        final Number total = (Number) em.createNativeQuery("""
                    SELECT COUNT(*)
                    FROM reviews r
                    WHERE r.tutor_id = :tutorId
                    """)
                .setParameter("tutorId", tutorId)
                .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = em.createNativeQuery("""
                    SELECT r.review_id
                    FROM reviews r
                    WHERE r.tutor_id = :tutorId
                    ORDER BY r.updated_at DESC, r.review_id DESC
                    """)
                .setParameter("tutorId", tutorId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());

        // +1: load the entities with tutor and student fetched, restore order via map
        final Map<Long, Review> byId = em.createQuery("""
                    SELECT DISTINCT r FROM Review r
                    JOIN FETCH r.tutor
                    JOIN FETCH r.student
                    WHERE r.reviewId IN :ids
                    """, Review.class)
                .setParameter("ids", ids)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(Review::getReviewId, Function.identity()));

        final List<Review> items = ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public PageDTO<Review> findByTutorNotReportedByUser(long tutorId, long userId, int page, int pageSize) {
        final Number total = (Number) em.createNativeQuery("""
                    SELECT COUNT(*)
                    FROM reviews r
                    WHERE r.tutor_id = :tutorId AND NOT EXISTS(
                        SELECT 1
                        FROM review_reports rr
                        WHERE rr.review_id = r.review_id
                            AND rr.reporter_user_id = :reporterUserId
                    )
                    """)
                .setParameter("tutorId", tutorId)
                .setParameter("reporterUserId", userId)
                .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = em.createNativeQuery("""
                    SELECT r.review_id
                    FROM reviews r
                    WHERE r.tutor_id = :tutorId AND NOT EXISTS(
                        SELECT 1
                        FROM review_reports rr
                        WHERE rr.review_id = r.review_id
                            AND rr.reporter_user_id = :reporterUserId
                    )
                    ORDER BY r.updated_at DESC, r.review_id DESC
                    """)
                .setParameter("tutorId", tutorId)
                .setParameter("reporterUserId", userId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());

        // +1: load the entities with their review and reporter fetched, restore order via map
        final Map<Long, Review> byId = em.createQuery("""
                    SELECT DISTINCT r FROM Review r
                    JOIN FETCH r.tutor
                    JOIN FETCH r.student
                    WHERE r.reviewId IN :ids
                    """, Review.class)
                .setParameter("ids", ids)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(Review::getReviewId, Function.identity()));

        final List<Review> items = ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    // HSQLDB's JDBC driver reports TIMESTAMPTZ columns under a JDBC type code
    // Hibernate's generic HSQLDialect cannot auto-discover a scalar type for
    // ("No Dialect mapping for JDBC type: 2014"). Declaring every column
    // explicitly (instead of only created_at/updated_at) because addScalar,
    // once used at all, replaces auto-discovery for the whole row rather than
    // only the columns it names. The timestamps use OffsetDateTimeType (same
    // type Hibernate uses for the entities' OffsetDateTime fields; the
    // instant is preserved); this sidesteps the gap without changing the SQL
    // itself. Same technique as ReservationJpaDao#queryWithCounterpart.
    @SuppressWarnings("unchecked")
    private NativeQuery<Object[]> scalarQuery(final String sql) {
        final NativeQuery<Object[]> query = em.createNativeQuery(sql).unwrap(NativeQuery.class);
        query.addScalar("review_id", StandardBasicTypes.LONG);
        query.addScalar("tutor_id", StandardBasicTypes.LONG);
        query.addScalar("student_id", StandardBasicTypes.LONG);
        query.addScalar("author_name", StandardBasicTypes.STRING);
        query.addScalar("rating", StandardBasicTypes.INTEGER);
        query.addScalar("comment", StandardBasicTypes.STRING);
        query.addScalar("created_at", OffsetDateTimeType.INSTANCE);
        query.addScalar("updated_at", OffsetDateTimeType.INSTANCE);
        return query;
    }

    private List<Review> rows(final NativeQuery<Object[]> query) {
        final List<Object[]> rows = query.getResultList();
        return rows.stream()
                .map(this::toReview)
                .collect(Collectors.toList());
    }

    private Review toReview(final Object[] row) {
        final Tutor tutor = em.getReference(Tutor.class, ((Number) row[1]).longValue());
        final User student = em.getReference(User.class, ((Number) row[2]).longValue());

        return new Review(
                ((Number) row[0]).longValue(),
                tutor,
                student,
                (String) row[3],
                ((Number) row[4]).intValue(),
                (String) row[5],
                (OffsetDateTime) row[6],
                (OffsetDateTime) row[7]);
    }

    @Override
    public int countByTutor(final long tutorId) {
        return ((Long) em.createQuery(
                "SELECT COUNT(r) FROM Review r WHERE r.tutor.id = :tutorId")
                .setParameter("tutorId", tutorId)
                .getSingleResult()).intValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<Long, RatingSummaryDTO> getSummaries(final List<Long> tutorIds) {
        if (tutorIds.isEmpty()) {
            return Collections.emptyMap();
        }

        final Map<Long, RatingSummaryDTO> summaries = new HashMap<>();
        final List<Object[]> rows = em.createNativeQuery(SELECT_SUMMARIES)
                .setParameter("tutorIds", tutorIds)
                .getResultList();
        for (final Object[] row : rows) {
            summaries.put(((Number) row[0]).longValue(),
                    new RatingSummaryDTO((BigDecimal) row[1], ((Number) row[2]).intValue()));
        }
        return summaries;
    }

    @Override
    public boolean delete(final long reviewId) {
        final Review review = em.find(Review.class, reviewId);
        if (review == null) {
            return false;
        }
        em.remove(review);
        return true;
    }
}
