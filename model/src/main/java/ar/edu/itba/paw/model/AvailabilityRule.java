package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class AvailabilityRule {

    private final long availabilityId;
    private final long tutorId;
    private final Short weekday;
    private final LocalTime timeStart;
    private final LocalTime timeEnd;
    private final LocalDate validFrom;
    private final LocalDate validUntil;

    public AvailabilityRule(
            Long availabilityId,
            Long tutorId,
            Short weekday,
            LocalTime timeStart,
            LocalTime timeEnd,
            LocalDate validFrom,
            LocalDate validUntil
    ) {
        this.availabilityId = availabilityId;
        this.tutorId = tutorId;
        this.weekday = weekday;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
        this.validFrom = validFrom;
        this.validUntil = validUntil;
    }

    public Long getAvailabilityId() {
        return availabilityId;
    }

    public Long getTutorId() {
        return tutorId;
    }

    public Short getWeekday() {
        return weekday;
    }

    public LocalTime getTimeStart() {
        return timeStart;
    }

    public LocalTime getTimeEnd() {
        return timeEnd;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }
}
