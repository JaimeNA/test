package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.Table;

@Entity
@Table(name = "review_reports")
public class ReviewReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_report_id", nullable = false)
    private long reviewReportId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_user_id", nullable = false)
    private User reporterUser;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime createdAt;

    ReviewReport() {
        // Just for Hibernate, we love you!
    }

    public ReviewReport(
            final long reviewReportId,
            final Review review,
            final User reporterUser,
            final OffsetDateTime createdAt) {
        this.reviewReportId = reviewReportId;
        this.review = review;
        this.reporterUser = reporterUser;
        this.createdAt = createdAt;
    }

    public ReviewReport(
            final Review review,
            final User reporterUser) {
        this.review = review;
        this.reporterUser = reporterUser;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = OffsetDateTime.now();
        }
    }

    public long getReviewReportId() {
        return reviewReportId;
    }

    public Review getReview() {
        return review;
    }

    public User getReporterUser() {
        return reporterUser;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof ReviewReport)) return false;
        return getReviewReportId() == ((ReviewReport) o).getReviewReportId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getReviewReportId());
    }
}