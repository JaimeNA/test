package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.ReviewReport;

public interface ReviewReportService {
    ReviewReport reportReview(long reviewId, long reporterUserId);

    void deleteByReviewId(long reviewId);
}
