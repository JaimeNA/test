package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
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

    @Column(name = "tutor_id", nullable = false)
    private long tutorId;

    @Column(name = "student_id", nullable = false)
    private long studentId;

    @Column(name = "time_end", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime timeEnd;

    protected ClassRecord() {
        // For Hibernate.
    }

    public ClassRecord(final long reservationId, final long tutorId, final long studentId,
                       final OffsetDateTime timeEnd) {
        this.reservationId = reservationId;
        this.tutorId = tutorId;
        this.studentId = studentId;
        this.timeEnd = timeEnd;
    }

    public long getReservationId() {
        return reservationId;
    }

    public long getTutorId() {
        return tutorId;
    }

    public long getStudentId() {
        return studentId;
    }

    public OffsetDateTime getTimeEnd() {
        return timeEnd;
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
