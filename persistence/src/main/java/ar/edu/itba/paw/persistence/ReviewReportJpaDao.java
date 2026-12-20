package ar.edu.itba.paw.persistence;

import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReviewReportSummaryDTO;

@Repository
public class ReviewReportJpaDao implements ReviewReportDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public ReviewReport create(final long reviewId, final long reporterUserId) {
        final Review review = em.getReference(Review.class, reviewId);
        final User reporter = em.getReference(User.class, reporterUserId);

        final ReviewReport report = new ReviewReport(review, reporter);
        em.persist(report);
        return report;
    }

    @Override
    public PageDTO<ReviewReportSummaryDTO> findReportedReviews(final int page, final int pageSize) {
        final List<ReviewReportSummaryDTO> items = em.createQuery("""
                    SELECT new ar.edu.itba.paw.model.dto.ReviewReportSummaryDTO(
                        rr.review.reviewId,
                        COUNT(DISTINCT rr.reporterUser.userId),
                        MAX(rr.createdAt)
                    )
                    FROM ReviewReport rr
                    GROUP BY rr.review.reviewId
                    ORDER BY MAX(rr.createdAt) DESC, rr.review.reviewId
                    """, ReviewReportSummaryDTO.class)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        return new PageDTO<>(items, page, pageSize, countReportedReviews());
    }

    @Override
    public int countReportedReviews() {
        return em.createQuery("SELECT COUNT(DISTINCT rr.review.reviewId) FROM ReviewReport rr", Long.class)
                .getSingleResult()
                .intValue();
    }

    @Override
    public void deleteByReview(final Review review) {
        em.createQuery("DELETE FROM ReviewReport rr WHERE rr.review = :review")
                .setParameter("review", review)
                .executeUpdate();
    }
}
