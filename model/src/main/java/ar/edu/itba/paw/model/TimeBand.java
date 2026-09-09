package ar.edu.itba.paw.model;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/**
 * Franja del dia con la que el alumno filtra ("busco alguien que de clases a
 * la tarde"). Un tutor entra en la franja si alguna de sus
 * {@link WeeklyTimeRange} se solapa con ella.
 */
public enum TimeBand {

    MORNING(LocalTime.of(6, 0), LocalTime.of(12, 0)),
    AFTERNOON(LocalTime.of(12, 0), LocalTime.of(18, 0)),
    // El dia termina a las 24:00, que LocalTime no representa: 23:59:59 es
    // tambien el tope que guarda availability_rules (ver TimeSlot#getEnd).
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
