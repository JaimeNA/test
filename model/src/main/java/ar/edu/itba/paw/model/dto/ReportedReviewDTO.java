package ar.edu.itba.paw.model.dto;

import java.time.OffsetDateTime;

import ar.edu.itba.paw.model.Review;

/** A review that has been reported, with how many distinct users reported it and when the latest report came. */
public class ReportedReviewDTO {

    private final Review review;
    private final int reporterCount;
    private final OffsetDateTime lastReportedAt;

    public ReportedReviewDTO(final Review review, final int reporterCount, final OffsetDateTime lastReportedAt) {
        this.review = review;
        this.reporterCount = reporterCount;
        this.lastReportedAt = lastReportedAt;
    }

    public Review getReview() { return review; }
    public int getReporterCount() { return reporterCount; }
    public OffsetDateTime getLastReportedAt() { return lastReportedAt; }
}
