package ar.edu.itba.paw.webapp.representation;

import ar.edu.itba.paw.model.WeeklyTimeRange;

/**
 * A block of the tutor's weekly agenda, as local times ({@code HH:mm}) of the
 * tutor's timezone, which the tutor representation carries. The end of the
 * day travels as {@code 24:00}. What a student books are the slots, which
 * are instants: this is the agenda as the tutor wrote it.
 */
public class AvailabilityRepresentation {

    /** {@code MONDAY..SUNDAY}, as a String: MOXy cannot reflect into java.time on Java 21. */
    private String day;
    private String start;
    private String end;

    public AvailabilityRepresentation() {
        // For MOXy.
    }

    public static AvailabilityRepresentation of(final WeeklyTimeRange range) {
        final AvailabilityRepresentation representation = new AvailabilityRepresentation();
        representation.day = Weekdays.toApi(range.getWeekday()).name();
        representation.start = TimeBandRepresentation.format(range.getTimeStart());
        representation.end = TimeBandRepresentation.format(range.getTimeEnd());
        return representation;
    }

    public String getDay() { return day; }
    public void setDay(final String day) { this.day = day; }

    public String getStart() { return start; }
    public void setStart(final String start) { this.start = start; }

    public String getEnd() { return end; }
    public void setEnd(final String end) { this.end = end; }
}
