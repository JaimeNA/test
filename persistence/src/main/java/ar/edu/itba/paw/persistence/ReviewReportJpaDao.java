package ar.edu.itba.paw.persistence;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.OffsetDateTimeType;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReviewReportSummaryDTO;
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

    // The grouped rows are all the DAO owns, so there is no second query to
    // load entities: ReviewService does that "+ 1" for the reviews. The
    // scalar types are declared because HSQLDB's TIMESTAMPTZ has no
    // auto-discoverable Hibernate type (same as ReviewJpaDao#scalarQuery).
    @Override
    @SuppressWarnings("unchecked")
    public PageDTO<ReviewReportSummaryDTO> findReportedReviews(final int page, final int pageSize) {
        final NativeQuery<Object[]> query = em.createNativeQuery("""
                    SELECT review_id AS review_id,
                           COUNT(DISTINCT reporter_user_id) AS reporter_count,
                           MAX(created_at) AS last_reported_at
                    FROM review_reports
                    GROUP BY review_id
                    ORDER BY MAX(created_at) DESC, review_id
                    """).unwrap(NativeQuery.class);
        query.addScalar("review_id", StandardBasicTypes.LONG);
        query.addScalar("reporter_count", StandardBasicTypes.INTEGER);
        query.addScalar("last_reported_at", OffsetDateTimeType.INSTANCE);

        final List<Object[]> rows = query
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        final List<ReviewReportSummaryDTO> items = rows.stream()
                .map(row -> new ReviewReportSummaryDTO((Long) row[0], (Integer) row[1], (OffsetDateTime) row[2]))
                .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, countReportedReviews());
    }

    @Override
    public int countReportedReviews() {
        return ((Number) em.createNativeQuery("SELECT COUNT(DISTINCT review_id) FROM review_reports")
                .getSingleResult()).intValue();
    }

    @Override
    public void deleteByReview(final Review review) {
        em.createQuery("DELETE FROM ReviewReport WHERE review = :review")
                .setParameter("review", review)
                .executeUpdate();
    }
}
