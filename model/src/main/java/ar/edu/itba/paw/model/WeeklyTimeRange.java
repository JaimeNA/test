package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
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
        return TimeSlot.boundaryAt(date, minutesOf(timeStart) / TimeSlot.SLOT_MINUTES, zone);
    }

    /** The instant this range ends at on a given date; a range reaching the end of the day ends at midnight. */
    public OffsetDateTime endOn(final LocalDate date, final ZoneId zone) {
        return TimeSlot.boundaryAt(date, minutesOf(timeEnd) / TimeSlot.SLOT_MINUTES, zone);
    }

    /**
     * Collapses loose 30' blocks into the contiguous ranges they stand for: the
     * tutor marks their agenda block by block, but each range is stored as a
     * single row. Repeated blocks are ignored and input order does not matter;
     * the result comes out sorted by day and time.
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

    /**
     * Inverse of {@link #merge(Collection)}: expands the ranges to the weekly
     * grid of 30' blocks the agenda editor draws, indexed as
     * {@code [day][block]}. A block is marked when the range covers it whole.
     */
    public static boolean[][] toSlotGrid(final Collection<WeeklyTimeRange> ranges) {
        final boolean[][] grid = new boolean[TimeSlot.DAYS_PER_WEEK][TimeSlot.SLOTS_PER_DAY];
        for (final WeeklyTimeRange range : ranges) {
            final int from = minutesOf(range.timeStart) / TimeSlot.SLOT_MINUTES;
            final int to = minutesOf(range.timeEnd) / TimeSlot.SLOT_MINUTES;
            for (int slot = from; slot < to; slot++) {
                grid[range.weekday][slot] = true;
            }
        }
        return grid;
    }

    /** End of the last block of the day: 23:59:59 counts as 24:00. */
    private static int minutesOf(final LocalTime time) {
        return time.getSecond() > 0
                ? TimeSlot.MINUTES_PER_DAY
                : time.getHour() * 60 + time.getMinute();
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
