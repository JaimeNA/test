package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A contiguous weekly slot: a day of the week and a time range, on the wall
 * clock of whoever wrote it (a tutor's agenda is written in their own zone).
 */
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

    /** True when the given date falls on this range's day of the week. */
    public boolean fallsOn(final LocalDate date) {
        return date.getDayOfWeek().getValue() - 1 == weekday;
    }

    /** The instant this range starts at on a given date, read in the zone it was written in. */
    public OffsetDateTime startOn(final LocalDate date, final ZoneId zone) {
        return date.atTime(timeStart).atZone(zone).toOffsetDateTime();
    }

    /** The instant this range ends at on a given date; a range reaching the end of the day ends at midnight. */
    public OffsetDateTime endOn(final LocalDate date, final ZoneId zone) {
        return reachesEndOfDay()
                ? date.plusDays(1).atStartOfDay(zone).toOffsetDateTime()
                : date.atTime(timeEnd).atZone(zone).toOffsetDateTime();
    }

    /** The end of the last block of the day is stored as 23:59:59, and stands for 24:00. */
    private boolean reachesEndOfDay() {
        return timeEnd.getSecond() > 0;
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
