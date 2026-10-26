package ar.edu.itba.paw.model.exceptions;

public class ReviewNotFoundException extends RuntimeException {

    private final Long reviewId;

    public ReviewNotFoundException(final long reviewId) {
        super("The specified review doesn't exists " + reviewId);
        this.reviewId = reviewId;
    }

    public Long getReviewId() {
        return reviewId;
    }
}