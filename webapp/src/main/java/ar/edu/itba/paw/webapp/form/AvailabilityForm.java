package ar.edu.itba.paw.webapp.form;

import java.time.DayOfWeek;
import java.time.LocalTime;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.webapp.representation.TimeBandRepresentation;
import ar.edu.itba.paw.webapp.representation.Weekdays;

/**
 * A weekly range in the body of {@code PUT /tutors/{id}}, as the tutor
 * representation writes it: a day and two times on the half hour, {@code 24:00}
 * being the end of the day. Strings, since MOXy cannot reflect into java.time.
 */
public class AvailabilityForm {

    private static final String DAY = "MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY";

    @NotNull
    @Pattern(regexp = DAY, message = "{api.validation.availability.day}")
    private String day;

    @NotNull
    @Pattern(regexp = TimeBandRepresentation.SLOT_TIME, message = "{api.validation.availability.time}")
    private String start;

    @NotNull
    @Pattern(regexp = TimeBandRepresentation.SLOT_TIME, message = "{api.validation.availability.time}")
    private String end;

    public AvailabilityForm() {
        // For MOXy.
    }

    /** Whether the range ends after it starts; only for a well-formed range. */
    public boolean endsAfterStart() {
        return startTime().isBefore(endTime());
    }

    /** Whether day and times match their patterns, so the range can be read. */
    public boolean wellFormed() {
        return day != null && start != null && end != null
                && day.matches(DAY) && start.matches(TimeBandRepresentation.SLOT_TIME)
                && end.matches(TimeBandRepresentation.SLOT_TIME);
    }

    /** Whether both ranges fall on the same day and share some time. */
    public boolean overlaps(final AvailabilityForm other) {
        return day.equals(other.day)
                && startTime().isBefore(other.endTime()) && other.startTime().isBefore(endTime());
    }

    public WeeklyTimeRange toModel() {
        return new WeeklyTimeRange(Weekdays.toModel(DayOfWeek.valueOf(day)), startTime(), endTime());
    }

    private LocalTime startTime() {
        return TimeBandRepresentation.parse(start);
    }

    private LocalTime endTime() {
        return TimeBandRepresentation.parse(end);
    }

    public String getDay() { return day; }
    public void setDay(final String day) { this.day = day; }

    public String getStart() { return start; }
    public void setStart(final String start) { this.start = start; }

    public String getEnd() { return end; }
    public void setEnd(final String end) { this.end = end; }
}
