package ar.edu.itba.paw.model;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeeklyTimeRangeTest {

    private static final short MONDAY = 0;
    private static final short WEDNESDAY = 2;
    private static final short LAST_SLOT_OF_DAY = 47;

    private static TimeSlot slot(final int weekday, final int index) {
        return new TimeSlot((short) weekday, (short) index);
    }

    @Test
    void sinBloquesNoHayFranjas() {
        assertTrue(WeeklyTimeRange.merge(Collections.emptyList()).isEmpty());
    }

    @Test
    void bloquesContiguosDelMismoDiaSeColapsanEnUnaFranja() {
        // 08:00, 08:30 y 09:00 -> 08:00 a 09:30
        final List<WeeklyTimeRange> ranges =
                WeeklyTimeRange.merge(Arrays.asList(slot(MONDAY, 16), slot(MONDAY, 17), slot(MONDAY, 18)));

        assertEquals(1, ranges.size());
        assertEquals(new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 30)), ranges.get(0));
    }

    @Test
    void unHuecoEntreBloquesAbreUnaFranjaNueva() {
        final List<WeeklyTimeRange> ranges =
                WeeklyTimeRange.merge(Arrays.asList(slot(MONDAY, 16), slot(MONDAY, 17), slot(MONDAY, 20)));

        assertEquals(
                Arrays.asList(
                        new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 0)),
                        new WeeklyTimeRange(MONDAY, LocalTime.of(10, 0), LocalTime.of(10, 30))),
                ranges);
    }

    @Test
    void bloquesDeDistintosDiasNoSeUnenAunqueSeanConsecutivos() {
        final List<WeeklyTimeRange> ranges =
                WeeklyTimeRange.merge(Arrays.asList(slot(MONDAY, 16), slot(WEDNESDAY, 17)));

        assertEquals(
                Arrays.asList(
                        new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(8, 30)),
                        new WeeklyTimeRange(WEDNESDAY, LocalTime.of(8, 30), LocalTime.of(9, 0))),
                ranges);
    }

    @Test
    void losBloquesDesordenadosYRepetidosDanElMismoResultado() {
        final List<WeeklyTimeRange> ranges = WeeklyTimeRange.merge(Arrays.asList(
                slot(MONDAY, 18), slot(MONDAY, 16), slot(MONDAY, 17), slot(MONDAY, 16)));

        assertEquals(
                Collections.singletonList(
                        new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 30))),
                ranges);
    }

    @Test
    void expandirUnaFranjaMarcaSoloSusBloques() {
        final boolean[][] grid = WeeklyTimeRange.toSlotGrid(Collections.singletonList(
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 30))));

        assertFalse(grid[MONDAY][15]);
        assertTrue(grid[MONDAY][16]);
        assertTrue(grid[MONDAY][17]);
        assertTrue(grid[MONDAY][18]);
        assertFalse(grid[MONDAY][19]);
        assertFalse(grid[WEDNESDAY][16]);
    }

    @Test
    void expandirYColapsarSonInversas() {
        final List<TimeSlot> slots = Arrays.asList(slot(MONDAY, 16), slot(MONDAY, 17), slot(WEDNESDAY, 40));
        final boolean[][] grid = WeeklyTimeRange.toSlotGrid(WeeklyTimeRange.merge(slots));

        for (short day = 0; day < TimeSlot.DAYS_PER_WEEK; day++) {
            for (short index = 0; index < TimeSlot.SLOTS_PER_DAY; index++) {
                assertEquals(slots.contains(slot(day, index)), grid[day][index],
                        "bloque " + day + "-" + index);
            }
        }
    }

    @Test
    void laFranjaQueLlegaAMedianocheMarcaElUltimoBloque() {
        // El fin de dia se guarda como 23:59:59, pero cubre el bloque entero.
        final boolean[][] grid = WeeklyTimeRange.toSlotGrid(Collections.singletonList(
                new WeeklyTimeRange(MONDAY, LocalTime.of(23, 30), LocalTime.of(23, 59, 59))));

        assertTrue(grid[MONDAY][LAST_SLOT_OF_DAY]);
    }

    @Test
    void elUltimoBloqueDelDiaTerminaAntesDeMedianoche() {
        // La franja no puede cerrar a las 24:00: no existe en LocalTime y
        // violaria el CHECK (time_end > time_start) de la tabla.
        final List<WeeklyTimeRange> ranges =
                WeeklyTimeRange.merge(Collections.singletonList(slot(MONDAY, LAST_SLOT_OF_DAY)));

        assertEquals(1, ranges.size());
        assertEquals(LocalTime.of(23, 30), ranges.get(0).getTimeStart());
        assertEquals(LocalTime.of(23, 59, 59), ranges.get(0).getTimeEnd());
    }
}
