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
import javax.persistence.Table;

/**
 * A student's review of a tutor: 1-5 stars plus an optional comment.
 */
@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_id")
    private long reviewId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tutor_id", nullable = false)
    private Tutor tutor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(nullable = false)
    private int rating;

    @Column(length = 1000)
    private String comment;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime updatedAt;

    protected Review() {
        // For Hibernate.
    }

    public Review(
            final long reviewId,
            final Tutor tutor,
            final User student,
            final int rating,
            final String comment,
            final OffsetDateTime createdAt,
            final OffsetDateTime updatedAt
    ) {
        this.reviewId = reviewId;
        this.tutor = tutor;
        this.student = student;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** A new review, before it is stored: created and last-edited now. */
    public Review(final Tutor tutor, final User student, final int rating, final String comment) {
        this(0L, tutor, student, rating, comment, OffsetDateTime.now(), OffsetDateTime.now());
    }

    public long getReviewId() { return reviewId; }
    public Tutor getTutor() { return tutor; }
    public User getStudent() { return student; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    /** Changes the stars and the comment of an existing review, moving its last-edited time to now. */
    public void edit(final int rating, final String comment) {
        this.rating = rating;
        this.comment = comment;
        this.updatedAt = OffsetDateTime.now();
    }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Review)) return false;
        return getReviewId() == ((Review) o).getReviewId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getReviewId());
    }
}
