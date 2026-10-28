package ar.edu.itba.paw.services;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.exceptions.ReviewNotFoundException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.persistence.ReviewReportDao;

@Service
public class ReviewReportServiceImpl implements ReviewReportService {

    private final ReviewReportDao reviewReportDao;
    private final ReviewService reviewService;
    // TODO: Maybe send an email notifying the admin
    //private final EmailService emailService;
    private final UserService userService;

    @Autowired
    public ReviewReportServiceImpl(
        final ReviewReportDao reviewReportDao, 
        final ReviewService reviewService,
        final UserService userService) {

        this.reviewReportDao = reviewReportDao;
        this.reviewService = reviewService;
        this.userService = userService;
    }

    @Override
    @Transactional
    public ReviewReport reportReview(long reviewId, long reporterUserId) {
        final Review review = reviewService.findById(reviewId)
            .orElseThrow(() -> new ReviewNotFoundException(reviewId));

        final User reporter = userService.findById(reporterUserId)
            .orElseThrow(() -> new UserNotFoundException(reporterUserId));

        return reviewReportDao.create(review, reporter);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasReportedReview(long reviewId, long reporterUserId) {
        return reviewReportDao.reportByUserExists(reviewId, reporterUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageDTO<ReviewReport> findByReporterUserId(long reporterUserId, int page, int pageSize) {
        return reviewReportDao.findByReporterUserId(reporterUserId, page, pageSize);
    }

    @Override
    @Transactional(readOnly = true)
    public PageDTO<ReviewReport> findAll(int page, int pageSize) {
        return reviewReportDao.findAll(page, pageSize);
    }

    @Override
    @Transactional
    public void deleteByReviewId(long reviewId) {
        reviewReportDao.deleteByReviewId(reviewId);
    }

    @Override
    @Transactional
    public void deleteByReporterUserId(long reporterUserId) {
        reviewReportDao.deleteByReporterUserId(reporterUserId);
    }
}