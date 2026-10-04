package ar.edu.itba.paw.model;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/**
 * A part of the day the student filters by ("I want someone who teaches in
 * the afternoon"). A tutor falls in the band if any of their
 * {@link WeeklyTimeRange}s overlaps it.
 */
public enum TimeBand {

    MORNING(LocalTime.of(6, 0), LocalTime.of(12, 0)),
    AFTERNOON(LocalTime.of(12, 0), LocalTime.of(18, 0)),
    // The day ends at 24:00, which LocalTime cannot represent: 23:59:59 is
    // also the upper bound availability_rules stores (see TimeSlot#getEnd).
    EVENING(LocalTime.of(18, 0), LocalTime.MAX.truncatedTo(ChronoUnit.SECONDS));

    private final LocalTime start;
    private final LocalTime end;

    TimeBand(final LocalTime start, final LocalTime end) {
        this.start = start;
        this.end = end;
    }

    public LocalTime getStart() { return start; }
    public LocalTime getEnd() { return end; }
}
