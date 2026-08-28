package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Franja semanal recurrente en la que el tutor acepta clases.
 * {@code validUntil} nulo significa "sin fecha de corte".
 */
public class AvailabilityRule {

    private final long availabilityId;
    private final long tutorId;
    private final short weekday;
    private final LocalTime timeStart;
    private final LocalTime timeEnd;
    private final LocalDate validFrom;
    private final LocalDate validUntil;

    public AvailabilityRule(
            final long availabilityId,
            final long tutorId,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final LocalDate validFrom,
            final LocalDate validUntil
    ) {
        this.availabilityId = availabilityId;
        this.tutorId = tutorId;
        this.weekday = weekday;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
        this.validFrom = validFrom;
        this.validUntil = validUntil;
    }

    public long getAvailabilityId() { return availabilityId; }
    public long getTutorId() { return tutorId; }
    public short getWeekday() { return weekday; }
    public LocalTime getTimeStart() { return timeStart; }
    public LocalTime getTimeEnd() { return timeEnd; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidUntil() { return validUntil; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AvailabilityRule)) return false;
        return availabilityId == ((AvailabilityRule) o).availabilityId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(availabilityId);
    }

    @Override
    public String toString() {
        return "AvailabilityRule{id=" + availabilityId + ", tutorId=" + tutorId + ", weekday=" + weekday + "}";
    }
}
