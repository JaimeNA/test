package ar.edu.itba.paw.services;

import java.util.Collection;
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

    /** @throws ar.edu.itba.paw.model.exceptions.ReviewNotFoundException if there is no review with that id. */
    Review getById(long reviewId);

    /** The reviews with those ids, with their student and tutor loaded; no order guaranteed, absent ids are skipped. */
    List<Review> findByIds(Collection<Long> reviewIds);

    /** A tutor's reviews, most recently edited first. */
    PageDTO<Review> getReviews(long tutorId, int page, int pageSize);

    PageDTO<Review> getReviewsNotReportedByUser(long tutorId, long userId, int page, int pageSize);

    /** {@link RatingSummaryDTO#EMPTY} for a tutor with no reviews. */
    RatingSummaryDTO getSummary(long tutorId);

    /** One summary per id that has at least one review; the rest are simply absent. */
    Map<Long, RatingSummaryDTO> getSummaries(List<Long> tutorIds);

    /**
     * Deletes the review; its reports go with it.
     *
     * @throws ar.edu.itba.paw.model.exceptions.ReviewNotFoundException if it no longer exists.
     */
    void deleteReview(Review review);
}
