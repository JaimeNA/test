package ar.edu.itba.paw.model;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Un bloque de 30' de la grilla semanal: dia de la semana (0=lunes..6=domingo)
 * mas indice de bloque (0=00:00..47=23:30). Es la unidad con la que el tutor
 * marca su disponibilidad en el calendario; la base guarda rangos contiguos
 * ({@link WeeklyTimeRange}), no bloques sueltos.
 */
public class TimeSlot {

    public static final int SLOT_MINUTES = 30;
    public static final int MINUTES_PER_DAY = 24 * 60;
    public static final int SLOTS_PER_DAY = MINUTES_PER_DAY / SLOT_MINUTES;
    public static final int DAYS_PER_WEEK = 7;

    private final short weekday;
    private final short index;

    public TimeSlot(final short weekday, final short index) {
        if (weekday < 0 || weekday >= DAYS_PER_WEEK) {
            throw new IllegalArgumentException("weekday fuera de rango: " + weekday);
        }
        if (index < 0 || index >= SLOTS_PER_DAY) {
            throw new IllegalArgumentException("indice de bloque fuera de rango: " + index);
        }
        this.weekday = weekday;
        this.index = index;
    }

    public short getWeekday() { return weekday; }
    public short getIndex() { return index; }

    public LocalTime getStart() {
        return LocalTime.MIDNIGHT.plusMinutes((long) index * SLOT_MINUTES);
    }

    /**
     * Fin del bloque. El ultimo bloque del dia termina a las 24:00, que
     * {@link LocalTime} no puede representar y que ademas violaria el
     * {@code CHECK (time_end > time_start)} de availability_rules: se guarda
     * como 23:59:59.
     */
    public LocalTime getEnd() {
        final int endMinutes = (index + 1) * SLOT_MINUTES;
        return endMinutes == MINUTES_PER_DAY
                ? LocalTime.MAX.truncatedTo(ChronoUnit.SECONDS)
                : LocalTime.MIDNIGHT.plusMinutes(endMinutes);
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof TimeSlot)) return false;
        final TimeSlot other = (TimeSlot) o;
        return weekday == other.weekday && index == other.index;
    }

    @Override
    public int hashCode() {
        return Objects.hash(weekday, index);
    }

    @Override
    public String toString() {
        return weekday + "-" + index;
    }
}
