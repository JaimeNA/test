package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class AvailabilityRule {

    private long availabilityId;
    private long tutorId;
    private Short weekday;
    private LocalTime timeStart;
    private LocalTime timeEnd;
    private LocalDate validFrom;
    private LocalDate validUntil;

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

    public void setAvailabilityId(Long availabilityId) {
        this.availabilityId = availabilityId;
    }

    public Long getTutorId() {
        return tutorId;
    }

    public void setTutorId(Long tutorId) {
        this.tutorId = tutorId;
    }

    public Short getWeekday() {
        return weekday;
    }

    public void setWeekday(Short weekday) {
        this.weekday = weekday;
    }

    public LocalTime getTimeStart() {
        return timeStart;
    }

    public void setTimeStart(LocalTime timeStart) {
        this.timeStart = timeStart;
    }

    public LocalTime getTimeEnd() {
        return timeEnd;
    }

    public void setTimeEnd(LocalTime timeEnd) {
        this.timeEnd = timeEnd;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDate validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }
}
