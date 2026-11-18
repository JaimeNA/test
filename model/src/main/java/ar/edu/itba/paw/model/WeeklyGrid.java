package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import ar.edu.itba.paw.model.dto.CalendarMonthDTO;

/**
 * Seven concrete days in 30' blocks, read on the wall clock of one zone: the
 * picture of an agenda a viewer gets, wherever they are.
 *
 * The columns keep the Monday-to-Sunday order of a week, but each one stands
 * for a concrete date: the first occurrence of that weekday on or after
 * {@code firstDay}. That is what lets a range written in another zone land
 * where the viewer sees it - two hours earlier, or on the previous evening -
 * and, because every column has a date, every block is an instant: what the
 * page paints is what a booking submits.
 *
 * A grid starts empty and is filled by {@link #mark marking} ranges and spans
 * on it. It is the accumulator the view reads, not a value the domain keeps.
 */
public final class WeeklyGrid {

    private final ZoneId zone;
    private final LocalDate firstDay;
    private final LocalDate minDate;
    private final LocalDate maxDate;
    private final boolean[][] cells = new boolean[Tutor.DAYS_PER_WEEK][Tutor.SLOTS_PER_DAY];

    public static final int SLOT_SECONDS = Tutor.SLOT_MINUTES*60;

    public static final int MAX_GRID_PAGES =
        (Tutor.SLOTS_PER_DAY*Tutor.DAYS_PER_WEEK + CalendarMonthDTO.CALENDAR_PAGE_SIZE - 1) / CalendarMonthDTO.CALENDAR_PAGE_SIZE + 1; // ceil + 1 page of slack
    
    public WeeklyGrid(final ZoneId zone, final LocalDate firstDay) {
        this(zone, firstDay, null, null);
    }

    public WeeklyGrid(final ZoneId zone, final LocalDate firstDay, final LocalDate minDate, final LocalDate maxDate) {
        this.zone = zone;
        this.firstDay = firstDay;
        this.minDate = minDate;
        this.maxDate = maxDate;
    }

    /** The zone whose wall clock the rows are. */
    public ZoneId getZone() { return zone; }

    /** The first of the seven days. */
    public LocalDate getFirstDay() { return firstDay; }

    /** Earliest bookable date in viewer's zone, or null if unconstrained. */
    public LocalDate getMinDate() { return minDate; }

    /** Latest bookable date in viewer's zone, or null if unconstrained. */
    public LocalDate getMaxDate() { return maxDate; }

    /** The instant the seven days start at. */
    public OffsetDateTime getStart() {
        return firstDay.atStartOfDay(zone).toOffsetDateTime();
    }

    /** The instant the seven days end at (exclusive). */
    public OffsetDateTime getEnd() {
        return firstDay.plusDays(Tutor.DAYS_PER_WEEK).atStartOfDay(zone).toOffsetDateTime();
    }

    /** The date column {@code day} (0=Monday) stands for. */
    public LocalDate dateOf(final int day) {
        final int firstWeekday = weekdayOf(firstDay);
        return firstDay.plusDays(Math.floorMod(day - firstWeekday, Tutor.DAYS_PER_WEEK));
    }

    /** The dates of the seven columns, Monday first. */
    public List<LocalDate> getDates() {
        final List<LocalDate> dates = new ArrayList<>(Tutor.DAYS_PER_WEEK);
        for (int day = 0; day < Tutor.DAYS_PER_WEEK; day++) {
            dates.add(dateOf(day));
        }
        return dates;
    }

    /**
     * Per column, Monday first, whether its date falls in the week after the
     * one {@code firstDay} is in: the columns before {@code firstDay}'s weekday
     * wrap around to next week, and the view flags them so they are not read
     * as this week's.
     */
    public List<Boolean> getNextWeek() {
        final int firstWeekday = weekdayOf(firstDay);
        final List<Boolean> nextWeek = new ArrayList<>(Tutor.DAYS_PER_WEEK);
        for (int day = 0; day < Tutor.DAYS_PER_WEEK; day++) {
            nextWeek.add(day < firstWeekday);
        }
        return nextWeek;
    }

    /** {@code [day][block]}, true where something was marked. The view reads it cell by cell. */
    public boolean[][] getCells() { return cells; }

    /** First hour with a marked block, so the view can trim the rows above it; 0 when nothing is marked. */
    public int getStartHour() {
        int first = Tutor.SLOTS_PER_DAY;
        for (final boolean[] row : cells) {
            for (int block = 0; block < first; block++) {
                if (row[block]) {
                    first = block;
                }
            }
        }
        return first == Tutor.SLOTS_PER_DAY ? 0 : first * Tutor.SLOT_MINUTES / 60;
    }

    /** The hour after the last marked block, rounded up to a whole hour; 24 when nothing is marked. */
    public int getEndHour() {
        int last = -1;
        for (final boolean[] row : cells) {
            for (int block = Tutor.SLOTS_PER_DAY - 1; block > last; block--) {
                if (row[block]) {
                    last = block;
                }
            }
        }
        return last < 0 ? 24 : ((last + 1) * Tutor.SLOT_MINUTES + 59) / 60;
    }

    /**
     * Marks the blocks a weekly range covers in this week, reading the range
     * on the wall clock it was written in. Zones apart, the occurrence that
     * falls inside these seven days may start on the eve of the first day or
     * end on the day after the last one, so those dates are looked at too.
     */
    public void mark(final WeeklyTimeRange range, final ZoneId rangeZone) {
        final LocalDate eve = firstDay.minusDays(1);
        final LocalDate dayAfter = firstDay.plusDays(Tutor.DAYS_PER_WEEK);
        for (LocalDate date = eve; !date.isAfter(dayAfter); date = date.plusDays(1)) {
            if (range.fallsOn(date)) {
                mark(range.startOn(date, rangeZone), range.endOn(date, rangeZone));
            }
        }
    }

    /**
     * Marks every block the span touches, whole or in part. What falls outside
     * the seven days is dropped: a span is never wrapped around to another week.
     */
    public void mark(final OffsetDateTime start, final OffsetDateTime end) {
        final ZonedDateTime from = start.atZoneSameInstant(zone);
        final ZonedDateTime to = end.atZoneSameInstant(zone);
        for (LocalDate date = from.toLocalDate(); !date.isAfter(to.toLocalDate()); date = date.plusDays(1)) {
            final int fromBlock = date.equals(from.toLocalDate()) ? blockOf(from.toLocalTime()) : 0;
            final int toBlock = date.equals(to.toLocalDate()) ? blockAfter(to.toLocalTime()) : Tutor.SLOTS_PER_DAY;
            markRow(date, fromBlock, toBlock);
        }
    }

    private void markRow(final LocalDate date, final int fromBlock, final int toBlock) {
        if (date.isBefore(firstDay) || !date.isBefore(firstDay.plusDays(Tutor.DAYS_PER_WEEK))) {
            return;
        }
        if (minDate != null && date.isBefore(minDate)) {
            return;
        }
        if (maxDate != null && date.isAfter(maxDate)) {
            return;
        }
        final boolean[] row = cells[weekdayOf(date)];
        for (int block = fromBlock; block < toBlock; block++) {
            row[block] = true;
        }
    }

    private static int weekdayOf(final LocalDate date) {
        return date.getDayOfWeek().getValue() - 1;
    }

    /** The block a time of day falls in. */
    private static int blockOf(final LocalTime time) {
        return time.toSecondOfDay() / SLOT_SECONDS;
    }

    /** The block after the last one a time of day touches: an exact boundary does not spill into the next block. */
    private static int blockAfter(final LocalTime time) {
        return (time.toSecondOfDay() + SLOT_SECONDS - 1) / SLOT_SECONDS;
    }
}
