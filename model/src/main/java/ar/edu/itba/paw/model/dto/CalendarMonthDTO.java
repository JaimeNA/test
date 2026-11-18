package ar.edu.itba.paw.model.dto;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import ar.edu.itba.paw.model.Reservation;

/** A month of a user's classes, grouped by the day they fall on in the viewer's zone. */
public class CalendarMonthDTO {

    public static int CALENDAR_PAGE_SIZE = 200;
    public static int MAX_CALENDAR_PAGES = 10;

    private final YearMonth month;
    private final Map<LocalDate, List<CalendarEntryDTO>> entriesByDay;
    private final Map<Long, List<Reservation>> conflicts;

    public CalendarMonthDTO(final YearMonth month, final Map<LocalDate, List<CalendarEntryDTO>> entriesByDay,
                            final Map<Long, List<Reservation>> conflicts) {
        this.month = month;
        this.entriesByDay = entriesByDay;
        this.conflicts = conflicts;
    }

    public YearMonth getMonth() { return month; }

    /** Days with at least one class, in date order; each list is ordered by start. */
    public Map<LocalDate, List<CalendarEntryDTO>> getEntriesByDay() { return entriesByDay; }

    /** Single reservations clashing with the user's pending weekly requests as tutor, keyed by the weekly request id. */
    public Map<Long, List<Reservation>> getConflicts() { return conflicts; }
}
