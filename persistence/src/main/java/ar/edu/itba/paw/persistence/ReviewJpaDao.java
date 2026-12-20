package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.RatingSummaryDTO;

@Repository
public class ReviewJpaDao implements ReviewDao {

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
        em.createQuery(
                        "SELECT r FROM Review r WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId",
                        Review.class)
                .setParameter("tutorId", tutorId)
                .setParameter("studentId", studentId)
                .getResultList()
                .stream()
                .findFirst()
                .ifPresent(review -> review.edit(rating, comment));
    }

    @Override
    public Optional<Review> findByTutorAndStudent(final long tutorId, final long studentId) {
        return em.createQuery(
                        "SELECT r FROM Review r JOIN FETCH r.student WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId",
                        Review.class)
                .setParameter("tutorId", tutorId)
                .setParameter("studentId", studentId)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public Optional<Review> findById(final long reviewId) {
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
        final int total = countByTutor(tutorId);

        // 1: only the ids for this page (page is 1-based)
        final List<Long> ids = em.createQuery("""
                    SELECT r.reviewId FROM Review r
                    WHERE r.tutor.id = :tutorId
                    ORDER BY r.updatedAt DESC, r.reviewId DESC
                    """, Long.class)
                .setParameter("tutorId", tutorId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        return fetchPageByIds(ids, page, pageSize, total);
    }

    @Override
    public PageDTO<Review> findByTutorNotReportedByUser(final long tutorId, final long userId,
                                                        final int page, final int pageSize) {
        final Long total = em.createQuery("""
                    SELECT COUNT(r) FROM Review r
                    WHERE r.tutor.id = :tutorId AND NOT EXISTS (
                        SELECT 1 FROM ReviewReport rr
                        WHERE rr.review = r AND rr.reporterUser.userId = :reporterUserId
                    )
                    """, Long.class)
                .setParameter("tutorId", tutorId)
                .setParameter("reporterUserId", userId)
                .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        final List<Long> ids = em.createQuery("""
                    SELECT r.reviewId FROM Review r
                    WHERE r.tutor.id = :tutorId AND NOT EXISTS (
                        SELECT 1 FROM ReviewReport rr
                        WHERE rr.review = r AND rr.reporterUser.userId = :reporterUserId
                    )
                    ORDER BY r.updatedAt DESC, r.reviewId DESC
                    """, Long.class)
                .setParameter("tutorId", tutorId)
                .setParameter("reporterUserId", userId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        return fetchPageByIds(ids, page, pageSize, total.intValue());
    }

    /** +1: load the entities with tutor and student fetched, restoring the SQL page order via map. */
    private PageDTO<Review> fetchPageByIds(final List<Long> ids, final int page, final int pageSize, final int total) {
        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total);
        }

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

        return new PageDTO<>(items, page, pageSize, total);
    }

    @Override
    public int countByTutor(final long tutorId) {
        return em.createQuery("SELECT COUNT(r) FROM Review r WHERE r.tutor.id = :tutorId", Long.class)
                .setParameter("tutorId", tutorId)
                .getSingleResult()
                .intValue();
    }

    @Override
    public Map<Long, RatingSummaryDTO> getSummaries(final List<Long> tutorIds) {
        if (tutorIds.isEmpty()) {
            return Collections.emptyMap();
        }

        // SUM + COUNT instead of AVG: HSQLDB truncates integer AVG to scale 0,
        // whereas dividing SUM by COUNT as BigDecimal gives exact fractional averages on both engines.
        final List<Object[]> rows = em.createQuery("""
                    SELECT r.tutor.id, SUM(r.rating), COUNT(r)
                    FROM Review r
                    WHERE r.tutor.id IN :tutorIds
                    GROUP BY r.tutor.id
                    """, Object[].class)
                .setParameter("tutorIds", tutorIds)
                .getResultList();

        final Map<Long, RatingSummaryDTO> summaries = new HashMap<>();
        for (final Object[] row : rows) {
            final long tutorId = ((Number) row[0]).longValue();
            final long sum = ((Number) row[1]).longValue();
            final int count = ((Number) row[2]).intValue();
            final BigDecimal average = BigDecimal.valueOf(sum)
                    .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
            summaries.put(tutorId, new RatingSummaryDTO(average, count));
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
