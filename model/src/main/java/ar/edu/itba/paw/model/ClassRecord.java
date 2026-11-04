package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

/**
 * That a CONFIRMED class happened, recorded independently of its {@link
 * Reservation} (see schema.sql's comment on {@code class_records}) so it
 * survives that reservation being cancelled/deleted afterwards — what lets a
 * student review a tutor even after cancelling a later, different booking
 * with them. The id is the reservation's own: the table has no surrogate key
 * of its own (see {@code schema.sql}).
 */
@Entity
@Table(name = "class_records")
public class ClassRecord {

    @Id
    @Column(name = "reservation_id")
    private long reservationId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tutor_id", nullable = false)
    private User tutor;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "time_end", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime timeEnd;

    /** When the student was invited to review this class; null until then. Written only by ReservationDao. */
    @Column(name = "review_prompted_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime reviewPromptedAt;

    protected ClassRecord() {
        // For Hibernate.
    }

    /** The record of a reservation's class: the tutor is the user behind its tutor profile. */
    public ClassRecord(final Reservation reservation) {
        this.reservationId = reservation.getReservationId();
        this.tutor = reservation.getTutor().getUser();
        this.student = reservation.getStudent();
        this.timeEnd = reservation.getTimeEnd();
    }

    public long getReservationId() {
        return reservationId;
    }

    public User getTutor() {
        return tutor;
    }

    public User getStudent() {
        return student;
    }

    public OffsetDateTime getTimeEnd() {
        return timeEnd;
    }

    public OffsetDateTime getReviewPromptedAt() {
        return reviewPromptedAt;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof ClassRecord)) return false;
        return getReservationId() == ((ClassRecord) o).getReservationId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getReservationId());
    }
}
