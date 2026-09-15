package ar.edu.itba.paw.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The projection of a wall-clock agenda onto the seven days a viewer sees, in
 * the viewer's own zone. 2026-09-14 is a Monday; in September Buenos Aires is
 * UTC-3, Lima UTC-5, Madrid UTC+2 and Tokyo UTC+9.
 */
class WeeklyGridTest {

    private static final short MONDAY = 0;
    private static final short SATURDAY = 5;
    private static final short SUNDAY = 6;
    private static final ZoneId BUENOS_AIRES = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final LocalDate A_MONDAY = LocalDate.of(2026, 9, 14);

    private static int markedBlocks(final WeeklyGrid grid) {
        int marked = 0;
        for (final boolean[] row : grid.getCells()) {
            for (final boolean cell : row) {
                if (cell) marked++;
            }
        }
        return marked;
    }

    private static void assertMarked(final WeeklyGrid grid, final int day, final int fromBlock, final int toBlock) {
        for (int block = fromBlock; block < toBlock; block++) {
            assertTrue(grid.getCells()[day][block], "block " + day + "-" + block + " should be marked");
        }
        assertEquals(toBlock - fromBlock, markedBlocks(grid), "no other block should be marked");
    }

    @Test
    void theColumnsKeepTheWeekdayOrderButEachStandsForTheNextDateOfThatWeekday() {
        final WeeklyGrid grid = new WeeklyGrid(BUENOS_AIRES, LocalDate.of(2026, 9, 16)); // a Wednesday

        assertEquals(List.of(
                LocalDate.of(2026, 9, 21), LocalDate.of(2026, 9, 22), LocalDate.of(2026, 9, 16),
                LocalDate.of(2026, 9, 17), LocalDate.of(2026, 9, 18), LocalDate.of(2026, 9, 19),
                LocalDate.of(2026, 9, 20)), grid.getDates());
    }

    @Test
    void theWeekStartsAtMidnightOfTheFirstDayInTheGridsZoneAndEndsSevenDaysLater() {
        final WeeklyGrid grid = new WeeklyGrid(MADRID, A_MONDAY);

        assertEquals(OffsetDateTime.parse("2026-09-14T00:00+02:00").toInstant(), grid.getStart().toInstant());
        assertEquals(OffsetDateTime.parse("2026-09-21T00:00+02:00").toInstant(), grid.getEnd().toInstant());
    }

    @CsvSource({
            // range zone,                    grid zone,                       weekday, start,    end,       expected day, from, to,  case
            "America/Argentina/Buenos_Aires,  America/Argentina/Buenos_Aires,  0,       08:00,    09:30,     0,            16,   19,  same zone",
            "America/Argentina/Buenos_Aires,  America/Lima,                    0,       15:00,    17:00,     0,            26,   30,  two hours behind",
            "America/Argentina/Buenos_Aires,  Europe/Madrid,                   0,       09:00,    10:00,     0,            28,   30,  five hours ahead",
            "America/Argentina/Buenos_Aires,  Europe/Madrid,                   6,       22:00,    23:59:59,  0,            6,    10,  wraps into the next day",
            "Asia/Tokyo,                      America/Argentina/Buenos_Aires,  0,       02:00,    04:00,     6,            28,   32,  wraps into the previous day"
    })
    @ParameterizedTest(name = "{8}")
    void aRangeLandsWhereTheViewerSeesIt(final ZoneId rangeZone, final ZoneId gridZone, final short weekday,
                                         final LocalTime start, final LocalTime end,
                                         final int expectedDay, final int fromBlock, final int toBlock,
                                         final String reason) {
        final WeeklyGrid grid = new WeeklyGrid(gridZone, A_MONDAY);

        grid.mark(new WeeklyTimeRange(weekday, start, end), rangeZone);

        assertMarked(grid, expectedDay, fromBlock, toBlock);
    }

    /**
     * Madrid leaves summer time on Sunday 2026-10-25: a Buenos Aires range is
     * five hours later on the Saturday before and four hours later on the
     * Monday after. Shifting by "the" offset would get one of them wrong.
     */
    @Test
    void theShiftFollowsDaylightSavingWithinTheWeek() {
        final WeeklyGrid grid = new WeeklyGrid(MADRID, LocalDate.of(2026, 10, 22)); // a Thursday

        grid.mark(new WeeklyTimeRange(SATURDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)), BUENOS_AIRES);
        grid.mark(new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)), BUENOS_AIRES);

        assertTrue(grid.getCells()[SATURDAY][28], "Saturday 24: still UTC+2, so 09:00 there is 14:00 here");
        assertTrue(grid.getCells()[MONDAY][26], "Monday 26: back to UTC+1, so 09:00 there is 13:00 here");
        assertFalse(grid.getCells()[MONDAY][28]);
        assertEquals(4, markedBlocks(grid));
    }

    @Test
    void aSpanOutsideTheSevenDaysIsNotWrappedAroundOntoThem() {
        final WeeklyGrid grid = new WeeklyGrid(BUENOS_AIRES, A_MONDAY);

        grid.mark(OffsetDateTime.parse("2026-09-28T09:00-03:00"), OffsetDateTime.parse("2026-09-28T10:00-03:00"));

        assertEquals(0, markedBlocks(grid));
    }

    @Test
    void aSpanMarksEveryBlockItTouchesEvenInPart() {
        final WeeklyGrid grid = new WeeklyGrid(BUENOS_AIRES, A_MONDAY);

        grid.mark(OffsetDateTime.parse("2026-09-14T09:10-03:00"), OffsetDateTime.parse("2026-09-14T09:40-03:00"));

        assertMarked(grid, MONDAY, 18, 20);
    }

    @Test
    void aSpanEndingAtMidnightMarksTheLastBlockAndNothingOfTheNextDay() {
        final WeeklyGrid grid = new WeeklyGrid(BUENOS_AIRES, A_MONDAY);

        grid.mark(OffsetDateTime.parse("2026-09-14T23:00-03:00"), OffsetDateTime.parse("2026-09-15T00:00-03:00"));

        assertMarked(grid, MONDAY, 46, 48);
    }

    @Test
    void aSpanCrossingMidnightMarksBothDays() {
        final WeeklyGrid grid = new WeeklyGrid(BUENOS_AIRES, A_MONDAY);

        grid.mark(OffsetDateTime.parse("2026-09-14T23:00-03:00"), OffsetDateTime.parse("2026-09-15T01:00-03:00"));

        assertTrue(grid.getCells()[MONDAY][46]);
        assertTrue(grid.getCells()[MONDAY][47]);
        assertTrue(grid.getCells()[MONDAY + 1][0]);
        assertTrue(grid.getCells()[MONDAY + 1][1]);
        assertEquals(4, markedBlocks(grid));
    }

    @Test
    void theHourSpanRunsFromTheFirstMarkedHourToTheLastRoundedUp() {
        final WeeklyGrid grid = new WeeklyGrid(BUENOS_AIRES, A_MONDAY);
        grid.mark(new WeeklyTimeRange((short) 4, LocalTime.of(14, 0), LocalTime.of(18, 30)), BUENOS_AIRES);
        grid.mark(new WeeklyTimeRange(MONDAY, LocalTime.of(8, 30), LocalTime.of(11, 0)), BUENOS_AIRES);

        assertEquals(8, grid.getStartHour());
        // 18:30 does not fit a row that runs 18:00 to 19:00: the span reaches 19.
        assertEquals(19, grid.getEndHour());
    }

    @Test
    void aRangeEndingOnTheHourDoesNotAddAnExtraRow() {
        final WeeklyGrid grid = new WeeklyGrid(BUENOS_AIRES, A_MONDAY);
        grid.mark(new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(18, 0)), BUENOS_AIRES);

        assertEquals(18, grid.getEndHour());
    }

    @Test
    void withNothingMarkedTheHourSpanIsTheWholeDay() {
        final WeeklyGrid grid = new WeeklyGrid(BUENOS_AIRES, A_MONDAY);

        assertEquals(0, grid.getStartHour());
        assertEquals(24, grid.getEndHour());
    }

    @Test
    void theBoundaryAfterTheLastBlockIsMidnightOfTheDayAfter() {
        assertEquals(OffsetDateTime.parse("2026-09-15T00:00-03:00").toInstant(),
                TimeSlot.boundaryAt(A_MONDAY, TimeSlot.SLOTS_PER_DAY, BUENOS_AIRES).toInstant());
        assertEquals(OffsetDateTime.parse("2026-09-14T09:30-03:00").toInstant(),
                TimeSlot.boundaryAt(A_MONDAY, 19, BUENOS_AIRES).toInstant());
    }
}
