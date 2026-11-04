package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.RatingSummaryDTO;
import ar.edu.itba.paw.model.Review;

public interface ReviewService {

    /**
     * Creates the student's review of this tutor, or updates it if they
     * already had one — one review per (tutor, student) pair.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException
     *         if the student never had a CONFIRMED, already-ended class with this tutor.
     * @throws ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException
     *         if two concurrent submissions raced past the existence check.
     */
    void saveReview(long studentId, long tutorId, int rating, String comment);

    /**
     * Whether the student may leave (or edit) a review of this tutor: only
     * someone who had a CONFIRMED, already-ended class with them.
     */
    boolean canReview(long studentId, long tutorId);

    /** The student's own review of this tutor, to prefill the edit form. */
    Optional<Review> findOwnReview(long studentId, long tutorId);

    Optional<Review> findById(long reviewId);

    /** A tutor's reviews, most recently edited first. */
    PageDTO<Review> getReviews(long tutorId, int page, int pageSize);

    PageDTO<Review> getReviewsNotReportedByUser(long tutorId, long userId, int page, int pageSize);

    /** {@link RatingSummaryDTO#EMPTY} for a tutor with no reviews. */
    RatingSummaryDTO getSummary(long tutorId);

    /** One summary per id that has at least one review; the rest are simply absent. */
    Map<Long, RatingSummaryDTO> getSummaries(List<Long> tutorIds);

    void deleteReview(final long reviewId);
}
