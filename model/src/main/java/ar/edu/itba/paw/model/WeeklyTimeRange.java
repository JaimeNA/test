package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;

/**
 * A contiguous weekly slot: a day of the week and a time range, on the wall
 * clock of whoever wrote it (a tutor's agenda is written in their own zone).
 */
public class WeeklyTimeRange {

    /**
     * The end of the last block of the day. 24:00 cannot be a {@link LocalTime},
     * so it is stored as 23:59:59 and stands for 24:00; every conversion
     * between that stored form and minutes or instants goes through this class.
     */
    public static final LocalTime END_OF_DAY = LocalTime.of(23, 59, 59);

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

    private boolean reachesEndOfDay() {
        return isEndOfDay(timeEnd);
    }

    /** True when a stored time stands for 24:00. */
    public static boolean isEndOfDay(final LocalTime time) {
        return time.getSecond() > 0;
    }

    /** Minutes into the day of a stored time; {@link #END_OF_DAY} counts as 24:00. */
    public static int minutesOf(final LocalTime time) {
        return isEndOfDay(time)
                ? Tutor.MINUTES_PER_DAY
                : time.getHour() * 60 + time.getMinute();
    }

    /** The time to store for a given number of minutes into the day; a whole day is stored as {@link #END_OF_DAY}. */
    public static LocalTime timeAtMinute(final int minutes) {
        return minutes == Tutor.MINUTES_PER_DAY
                ? END_OF_DAY
                : LocalTime.MIDNIGHT.plusMinutes(minutes);
    }

    /**
     * The time to store as the end of a span that starts at {@code start}: a span
     * ending at midnight of a later day ends at {@link #END_OF_DAY}.
     */
    public static LocalTime endTimeOf(final ZonedDateTime start, final ZonedDateTime end) {
        return end.toLocalTime().equals(LocalTime.MIDNIGHT) && end.toLocalDate().isAfter(start.toLocalDate())
                ? END_OF_DAY
                : end.toLocalTime();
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
