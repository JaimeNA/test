package ar.edu.itba.paw.persistence;

import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReviewReportSummaryDTO;

public interface ReviewReportDao {
    ReviewReport create(long reviewId, long reporterUserId);

    /** Reported reviews, the one reported most recently first; one entry per review, however many reports it has. */
    PageDTO<ReviewReportSummaryDTO> findReportedReviews(int page, int pageSize);

    /** How many distinct reviews have at least one report. */
    int countReportedReviews();

    void deleteByReview(Review review);
}
