package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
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
 * One weekly slot of a tutor's agenda, as stored. Editing the agenda never
 * deletes a slot ({@code reservations.availability_id} references it): it
 * expires it ({@code valid_until}) and adds the new ones. Outside persistence
 * a slot is just its {@link WeeklyTimeRange}.
 */
@Entity
@Table(name = "availability_rules")
public class AvailabilityRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "availability_id")
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tutor_id", nullable = false)
    private Tutor tutor;

    @Column(nullable = false)
    private short weekday;

    @Column(name = "time_start", nullable = false)
    private LocalTime timeStart;

    @Column(name = "time_end", nullable = false)
    private LocalTime timeEnd;

    /**
     * Read-only: inserts leave this to the column default ({@code CURRENT_DATE}),
     * so the database's date decides which slots are current.
     */
    @Column(name = "valid_from", insertable = false, updatable = false)
    private LocalDate validFrom;

    /**
     * Exclusive: the slot stops being current on this day.
     */
    @Column(name = "valid_until")
    private LocalDate validUntil;

    protected AvailabilityRule() {
        // For Hibernate.
    }

    /** A slot valid from today (the database's), before it is stored. */
    public AvailabilityRule(final Tutor tutor, final WeeklyTimeRange range) {
        this.tutor = tutor;
        this.weekday = range.getWeekday();
        this.timeStart = range.getTimeStart();
        this.timeEnd = range.getTimeEnd();
    }

    public long getId() { return id; }
    public Tutor getTutor() { return tutor; }
    public long getTutorId() { return tutor == null ? 0L : tutor.getId(); }

    public WeeklyTimeRange toRange() {
        return new WeeklyTimeRange(weekday, timeStart, timeEnd);
    }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof AvailabilityRule)) return false;
        return getId() == ((AvailabilityRule) o).getId();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "AvailabilityRule{id=" + id + ", tutorId=" + getTutorId() + ", " + toRange() + "}";
    }
}
