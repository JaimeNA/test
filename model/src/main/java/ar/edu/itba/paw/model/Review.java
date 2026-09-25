package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * A student's review of a tutor: 1-5 stars plus an optional comment. Carries
 * the author's display name, not a full {@link User} — same reasoning as
 * {@link ReservationWithCounterpart}: the view needs a name, not every
 * column of the author's account.
 */
public class Review {

    private final long reviewId;
    private final long tutorId;
    private final long studentId;
    private final String authorName;
    private final int rating;
    private final String comment;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public Review(
            final long reviewId,
            final long tutorId,
            final long studentId,
            final String authorName,
            final int rating,
            final String comment,
            final OffsetDateTime createdAt,
            final OffsetDateTime updatedAt
    ) {
        this.reviewId = reviewId;
        this.tutorId = tutorId;
        this.studentId = studentId;
        this.authorName = authorName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getReviewId() { return reviewId; }
    public long getTutorId() { return tutorId; }
    public long getStudentId() { return studentId; }
    public String getAuthorName() { return authorName; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Review)) return false;
        return reviewId == ((Review) o).reviewId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(reviewId);
    }
}
