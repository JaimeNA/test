package ar.edu.itba.paw.model.exceptions;

/** Two concurrent submissions from the same student raced past the existence check; only one favorite survives. */
public class ReviewReportAlreadyExistsException extends RuntimeException {

    private final long reviewId;
    private final long reporterId;

    public ReviewReportAlreadyExistsException(final long reviewId, final long reporterId) {
        super("User " + reporterId + " already reported " + reviewId);
        this.reviewId = reviewId;
        this.reporterId = reporterId;
    }

    public long getReviewId() { return reviewId; }
    public long getReporterId() { return reporterId; }
}
