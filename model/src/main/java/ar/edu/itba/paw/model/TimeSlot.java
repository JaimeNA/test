package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * A 30' block of the weekly grid: weekday (0=Monday..6=Sunday) plus block index
 * (0=00:00..47=23:30). It is the unit a tutor marks their availability with on
 * the calendar; the database stores contiguous ranges ({@link WeeklyTimeRange}),
 * not single blocks.
 *
 * The grid is wall clock: a block means the same hour of the day wherever it
 * is read, and only becomes an instant once a date and a zone are put to it
 * ({@link #boundaryAt(LocalDate, int, ZoneId)}).
 */
public class TimeSlot {

    public static final int SLOT_MINUTES = 30;
    public static final int MINUTES_PER_DAY = 24 * 60;
    public static final int SLOTS_PER_DAY = MINUTES_PER_DAY / SLOT_MINUTES;
    public static final int DAYS_PER_WEEK = 7;

    /**
     * The zone the weekly agenda is wall clock in. Everything that happens at a
     * point in time (a reservation, the moment a profile was created) travels as
     * an {@link java.time.OffsetDateTime}; turning one of those into a block of
     * this grid, or a block back into an instant, goes through this zone.
     *
     * TODO: read it from the tutor's profile, once it carries one.
     */
    public static final ZoneId AGENDA_ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    private final short weekday;
    private final short index;

    public TimeSlot(final short weekday, final short index) {
        if (weekday < 0 || weekday >= DAYS_PER_WEEK) {
            throw new IllegalArgumentException("weekday out of range: " + weekday);
        }
        if (index < 0 || index >= SLOTS_PER_DAY) {
            throw new IllegalArgumentException("block index out of range: " + index);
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
     * End of the block. The last block of the day ends at 24:00, which
     * {@link LocalTime} cannot represent and which would also break the
     * {@code CHECK (time_end > time_start)} of availability_rules: it is stored
     * as 23:59:59.
     */
    public LocalTime getEnd() {
        final int endMinutes = (index + 1) * SLOT_MINUTES;
        return endMinutes == MINUTES_PER_DAY
                ? LocalTime.MAX.truncatedTo(ChronoUnit.SECONDS)
                : LocalTime.MIDNIGHT.plusMinutes(endMinutes);
    }

    /**
     * The instant a block boundary of a given date is at, read on the wall
     * clock of a zone. Boundary {@code n} is the start of block {@code n}, so
     * boundary {@value #SLOTS_PER_DAY} is the end of the last block: midnight of
     * the day after.
     */
    public static OffsetDateTime boundaryAt(final LocalDate date, final int boundary, final ZoneId zone) {
        if (boundary < 0 || boundary > SLOTS_PER_DAY) {
            throw new IllegalArgumentException("block boundary out of range: " + boundary);
        }
        if (boundary == SLOTS_PER_DAY) {
            return date.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        }
        return date.atTime(LocalTime.MIDNIGHT.plusMinutes((long) boundary * SLOT_MINUTES))
                .atZone(zone)
                .toOffsetDateTime();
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
