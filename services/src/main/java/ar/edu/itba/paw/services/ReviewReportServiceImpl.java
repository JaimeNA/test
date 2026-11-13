package ar.edu.itba.paw.services;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.exceptions.ReviewNotFoundException;
import ar.edu.itba.paw.persistence.ReviewReportDao;

@Service
public class ReviewReportServiceImpl implements ReviewReportService {

    private final ReviewReportDao reviewReportDao;
    private final ReviewService reviewService;

    @Autowired
    public ReviewReportServiceImpl(
        final ReviewReportDao reviewReportDao, 
        final ReviewService reviewService) {

        this.reviewReportDao = reviewReportDao;
        this.reviewService = reviewService;
    }

    @Override
    @Transactional
    public ReviewReport reportReview(long reviewId, long reporterUserId) {
        return reviewReportDao.create(reviewId, reporterUserId);
    }

    @Override
    @Transactional
    public void deleteByReviewId(long reviewId) {
        final Review review = reviewService.findById(reviewId)
                .orElseThrow(() -> new ReviewNotFoundException(reviewId));
        reviewReportDao.deleteByReview(review);
    }
}
