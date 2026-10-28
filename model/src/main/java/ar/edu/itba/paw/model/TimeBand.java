package ar.edu.itba.paw.model;

import java.time.LocalTime;

/**
 * A part of the day the student filters by ("I want someone who teaches in
 * the afternoon"). A tutor falls in the band if any of their
 * {@link WeeklyTimeRange}s overlaps it.
 */
public enum TimeBand {

    MORNING(LocalTime.of(6, 0), LocalTime.of(12, 0)),
    AFTERNOON(LocalTime.of(12, 0), LocalTime.of(18, 0)),
    EVENING(LocalTime.of(18, 0), WeeklyTimeRange.END_OF_DAY);

    private final LocalTime start;
    private final LocalTime end;

    TimeBand(final LocalTime start, final LocalTime end) {
        this.start = start;
        this.end = end;
    }

    public LocalTime getStart() { return start; }
    public LocalTime getEnd() { return end; }
}
