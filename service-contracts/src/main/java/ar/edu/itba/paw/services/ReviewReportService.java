package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReportedReviewDTO;

public interface ReviewReportService {
    ReviewReport reportReview(long reviewId, long reporterUserId);

    /** The reviews with reports, in the order the DAO ranks them, one page at a time. */
    PageDTO<ReportedReviewDTO> findReportedReviews(int page, int pageSize);

    int countReportedReviews();

    /**
     * Discards every report of the review, keeping the review.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReviewNotFoundException if it no longer exists.
     */
    void dismiss(long reviewId);
}
