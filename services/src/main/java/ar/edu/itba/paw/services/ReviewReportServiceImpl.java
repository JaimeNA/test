package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReportedReviewDTO;
import ar.edu.itba.paw.model.dto.ReviewReportSummaryDTO;
import ar.edu.itba.paw.persistence.ReviewReportDao;

@Service
public class ReviewReportServiceImpl implements ReviewReportService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReviewReportServiceImpl.class);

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
    @Transactional(readOnly = true)
    public PageDTO<ReportedReviewDTO> findReportedReviews(final int page, final int pageSize) {
        final PageDTO<ReviewReportSummaryDTO> summaries = reviewReportDao.findReportedReviews(page, pageSize);
        if (summaries.isEmpty()) {
            return new PageDTO<>(List.of(), summaries.getPage(), summaries.getPageSize(), summaries.getTotalItems());
        }

        final Map<Long, Review> reviewsById = reviewService
                .findByIds(summaries.getItems().stream().map(ReviewReportSummaryDTO::getReviewId).toList())
                .stream()
                .collect(Collectors.toMap(Review::getReviewId, Function.identity()));

        final List<ReportedReviewDTO> items = summaries.getItems().stream()
                .filter(summary -> reviewsById.containsKey(summary.getReviewId()))
                .map(summary -> new ReportedReviewDTO(
                        reviewsById.get(summary.getReviewId()), summary.getReporterCount(), summary.getLastReportedAt()))
                .toList();
        return new PageDTO<>(items, summaries.getPage(), summaries.getPageSize(), summaries.getTotalItems());
    }

    @Override
    @Transactional(readOnly = true)
    public int countReportedReviews() {
        return reviewReportDao.countReportedReviews();
    }

    @Override
    @Transactional
    public void dismiss(final long reviewId) {
        final Review review = reviewService.getById(reviewId);
        reviewReportDao.deleteByReview(review);
        LOGGER.info("Reports dismissed: reviewId={}", review.getReviewId());
    }
}
