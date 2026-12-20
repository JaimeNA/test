package ar.edu.itba.paw.model.dto;

import java.time.OffsetDateTime;

/** The reports a review has received, grouped: how many distinct users reported it and when the latest report came. */
public class ReviewReportSummaryDTO {

    private final long reviewId;
    private final int reporterCount;
    private final OffsetDateTime lastReportedAt;

    public ReviewReportSummaryDTO(final long reviewId, final int reporterCount, final OffsetDateTime lastReportedAt) {
        this.reviewId = reviewId;
        this.reporterCount = reporterCount;
        this.lastReportedAt = lastReportedAt;
    }

    /** Constructor used by JPQL constructor expressions where {@code COUNT(DISTINCT ...)} returns {@code Long}. */
    public ReviewReportSummaryDTO(final long reviewId, final long reporterCount, final OffsetDateTime lastReportedAt) {
        this(reviewId, Math.toIntExact(reporterCount), lastReportedAt);
    }

    public long getReviewId() { return reviewId; }
    public int getReporterCount() { return reporterCount; }
    public OffsetDateTime getLastReportedAt() { return lastReportedAt; }
}
