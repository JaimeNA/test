package ar.edu.itba.paw.webapp.representation;

import java.time.DayOfWeek;

/**
 * The model numbers weekdays 0 (Monday) to 6 (Sunday); the API names them
 * with {@link DayOfWeek} ({@code MONDAY..SUNDAY}), which JAX-RS also converts
 * from a query parameter on its own.
 */
public final class Weekdays {

    private Weekdays() {
    }

    public static DayOfWeek toApi(final short weekday) {
        return DayOfWeek.of(weekday + 1);
    }

    public static short toModel(final DayOfWeek day) {
        return (short) (day.getValue() - 1);
    }
}
