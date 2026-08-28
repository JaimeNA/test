package ar.edu.itba.paw.model;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Franja semanal contigua: un dia de la semana y un rango horario. */
public class WeeklyTimeRange {

    private final short weekday;
    private final LocalTime timeStart;
    private final LocalTime timeEnd;

    public WeeklyTimeRange(final short weekday, final LocalTime timeStart, final LocalTime timeEnd) {
        this.weekday = weekday;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
    }

    public short getWeekday() { return weekday; }
    public LocalTime getTimeStart() { return timeStart; }
    public LocalTime getTimeEnd() { return timeEnd; }

    /**
     * Colapsa bloques sueltos de 30' en las franjas contiguas que representan:
     * el tutor marca su agenda bloque por bloque, pero cada franja se guarda
     * como una sola fila. Los bloques repetidos se ignoran y el orden de
     * entrada no importa; el resultado sale ordenado por dia y hora.
     */
    public static List<WeeklyTimeRange> merge(final Collection<TimeSlot> slots) {
        final List<TimeSlot> ordered = slots.stream()
                .distinct()
                .sorted(Comparator.comparingInt(TimeSlot::getWeekday).thenComparingInt(TimeSlot::getIndex))
                .collect(Collectors.toList());

        final List<WeeklyTimeRange> ranges = new ArrayList<>();
        TimeSlot rangeStart = null;
        TimeSlot previous = null;

        for (final TimeSlot slot : ordered) {
            if (previous == null) {
                rangeStart = slot;
            } else if (!isContiguous(previous, slot)) {
                ranges.add(between(rangeStart, previous));
                rangeStart = slot;
            }
            previous = slot;
        }
        if (previous != null) {
            ranges.add(between(rangeStart, previous));
        }

        return ranges;
    }

    private static boolean isContiguous(final TimeSlot previous, final TimeSlot next) {
        return previous.getWeekday() == next.getWeekday() && next.getIndex() == previous.getIndex() + 1;
    }

    private static WeeklyTimeRange between(final TimeSlot first, final TimeSlot last) {
        return new WeeklyTimeRange(first.getWeekday(), first.getStart(), last.getEnd());
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof WeeklyTimeRange)) return false;
        final WeeklyTimeRange other = (WeeklyTimeRange) o;
        return weekday == other.weekday
                && timeStart.equals(other.timeStart)
                && timeEnd.equals(other.timeEnd);
    }

    @Override
    public int hashCode() {
        return Objects.hash(weekday, timeStart, timeEnd);
    }

    @Override
    public String toString() {
        return "WeeklyTimeRange{weekday=" + weekday + ", " + timeStart + "-" + timeEnd + "}";
    }
}
