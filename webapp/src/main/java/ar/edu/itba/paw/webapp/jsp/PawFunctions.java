package ar.edu.itba.paw.webapp.jsp;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Date;

/**
 * EL functions for the tag files: the bridge between {@link OffsetDateTime},
 * mandatory for every instant in the domain (AGENTS.md), and
 * {@code java.util.Date}, the only type JSTL's {@code fmt} tags accept. A
 * function declared in a TLD is the standard way to call a one-line static
 * method from EL — it is not Java code inside a JSP.
 */
public final class PawFunctions {

    private PawFunctions() {
    }

    public static Date asDate(final OffsetDateTime instant) {
        return instant == null ? null : Date.from(instant.toInstant());
    }

    public static Date asDateFromLocalDate(final LocalDate date) {
        return date == null ? null : java.sql.Date.valueOf(date);
    }

    public static OffsetDateTime nowUtc() {
        return OffsetDateTime.now();
    }

    public static boolean isAfter(final OffsetDateTime a, final OffsetDateTime b) {
        return a != null && b != null && a.isAfter(b);
    }
}
