package ar.edu.itba.paw.services;

import java.util.Optional;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ReviewReport;

public interface ReviewReportService {
    ReviewReport reportReview(long reviewId, long reporterUserId);
    boolean hasReportedReview(long reviewId, long reporterUserId);

    PageDTO<ReviewReport> findAll(int page, int pageSize);
    PageDTO<ReviewReport> findByReporterUserId(long reporterUserId, int page, int pageSize);
    
    void deleteByReviewId(long reviewId);
    
    void deleteByReporterUserId(long reporterUserId);
}