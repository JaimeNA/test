package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;

/**
 * A student's review of a tutor: 1-5 stars plus an optional comment. Carries
 * the author's display name, not a full {@link User} — same reasoning as
 * {@link ReservationWithCounterpart}: the view needs a name, not every
 * column of the author's account. {@code authorName} is not a column of
 * {@code reviews}: it comes from the JOIN against {@code users} that
 * {@code ReviewJpaDao}'s read queries already do, same as before this class
 * was a JPA entity.
 */
@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_id")
    private long reviewId;

    @Column(name = "tutor_id", nullable = false)
    private long tutorId;

    @Column(name = "student_id", nullable = false)
    private long studentId;

    @Transient
    private String authorName;

    @Column(nullable = false, columnDefinition = "SMALLINT")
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

    /** A new review, before it is stored: created and last-edited now. */
    public Review(final long tutorId, final long studentId, final int rating, final String comment) {
        this(0L, tutorId, studentId, null, rating, comment, OffsetDateTime.now(), OffsetDateTime.now());
    }

    public long getReviewId() { return reviewId; }
    public long getTutorId() { return tutorId; }
    public long getStudentId() { return studentId; }
    public String getAuthorName() { return authorName; }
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
