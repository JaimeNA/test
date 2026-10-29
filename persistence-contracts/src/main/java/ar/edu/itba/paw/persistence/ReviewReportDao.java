package ar.edu.itba.paw.persistence;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.User;

public interface ReviewReportDao {
    ReviewReport create(long reviewId, long reporterUserId);
    
    PageDTO<ReviewReport> findAll(int page, int pageSize);
    PageDTO<ReviewReport> findByReporterUserId(long reporterUserId, int page, int pageSize);
    
    boolean reportByUserExists(long reviewId, long reporterUserId);

    void deleteByReviewId(long reviewId);
    
    void deleteByReporterUserId(long reporterUserId);
}