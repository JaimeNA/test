package ar.edu.itba.paw.persistence;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import java.util.Collections;
import java.util.Arrays;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.User;

@Repository
public class ReviewReportJpaDao implements ReviewReportDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public ReviewReport create(long reviewId, long reporterUserId) {

        final Review review = em.getReference(Review.class, reviewId);
        final User reporter = em.getReference(User.class, reporterUserId);

        final ReviewReport report = new ReviewReport(review, reporter);
        em.persist(report);
        return report;
    }

    @Override
    public PageDTO<ReviewReport> findAll(int page, int pageSize) {
        final Number total = (Number) em.createNativeQuery("""
                    SELECT COUNT(*)
                    FROM review_reports
                    """)
                .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = em.createNativeQuery("""
                    SELECT review_report_id
                    FROM review_reports
                    ORDER BY created_at DESC, review_report_id DESC
                    """)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());

        // +1: load the entities with their review and reporter fetched, restore order via map
        final Map<Long, ReviewReport> byId = em.createQuery("""
                    SELECT DISTINCT r FROM ReviewReport r
                    JOIN FETCH r.review
                    JOIN FETCH r.reporterUser
                    WHERE r.reviewReportId IN :ids
                    """, ReviewReport.class)
                .setParameter("ids", ids)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(ReviewReport::getReviewReportId, Function.identity()));

        final List<ReviewReport> items = ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public PageDTO<ReviewReport> findByReporterUserId(long reporterUserId, int page, int pageSize) {
        final Number total = (Number) em.createNativeQuery("""
                SELECT COUNT(*)
                FROM review_reports
                WHERE reporter_user_id = :reporterUserId
                """)
            .setParameter("reporterUserId", reporterUserId)
            .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = em.createNativeQuery("""
                SELECT review_report_id
                FROM review_reports
                WHERE reporter_user_id = :reporterUserId
                ORDER BY created_at DESC, review_report_id DESC
                """)
            .setParameter("reporterUserId", reporterUserId)
            .setFirstResult((page - 1) * pageSize)
            .setMaxResults(pageSize)
            .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());

        // +1: load the entities with the tutor, its user and its languages fetched, restore order via map
        final Map<Long, ReviewReport> byId = em.createQuery("""
                SELECT DISTINCT r FROM ReviewReport r
                JOIN FETCH r.review
                JOIN FETCH r.reporterUser
                WHERE r.reviewReportId IN :ids
                """, ReviewReport.class)
            .setParameter("ids", ids)
            .getResultList()
            .stream()
            .collect(Collectors.toMap(ReviewReport::getReviewReportId, Function.identity()));

        final List<ReviewReport> items = ids.stream()
            .map(byId::get)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public boolean reportByUserExists(long reviewId, long reporterUserId) {
        final long count = em.createQuery(
                "SELECT COUNT(r) FROM ReviewReport r WHERE r.review.reviewId = :reviewId AND r.reporterUser.userId = :reporterUserId",
                Long.class).setParameter("reviewId", reviewId)
                .setParameter("reporterUserId", reporterUserId)
                .getSingleResult();

        return count > 0;
    }

    @Override
    public void deleteByReviewId(long reviewId) {
        em.createQuery("DELETE FROM ReviewReport WHERE review.reviewId = :reviewId")
                .setParameter("reviewId", reviewId)
                .executeUpdate();
    }

    @Override
    public void deleteByReporterUserId(long reporterUserId) {
        em.createQuery("DELETE FROM ReviewReport WHERE reporterUser.userId = :reporterUserId")
                .setParameter("reporterUserId", reporterUserId)
                .executeUpdate();
    }
}