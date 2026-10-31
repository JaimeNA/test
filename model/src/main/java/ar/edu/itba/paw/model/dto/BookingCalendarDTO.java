package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.WeeklyGrid;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the tutor page paints: the tutor, the agenda they published and the
 * hours already taken by single and recurring classes, both grids read on the
 * viewer's clock for the same seven days.
 */
public final class BookingCalendarDTO {

    private final Tutor tutor;
    private final WeeklyGrid availability;
    private final WeeklyGrid booked;
    private final WeeklyGrid recurringBooked;
    private final WeeklyGrid effectiveRecurringBooked;
    private final LocalDate currentWeek;
    private final LocalDate prevWeek;
    private final LocalDate nextWeek;
    private final List<LocalDate> recurringDates;

    public BookingCalendarDTO(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked,
                              final WeeklyGrid recurringBooked, final WeeklyGrid effectiveRecurringBooked,
                              final LocalDate currentWeek, final LocalDate prevWeek, final LocalDate nextWeek,
                              final List<LocalDate> recurringDates) {
        this.tutor = tutor;
        this.availability = availability;
        this.booked = booked;
        this.recurringBooked = recurringBooked;
        this.effectiveRecurringBooked = effectiveRecurringBooked;
        this.currentWeek = currentWeek != null ? currentWeek : (availability != null ? availability.getFirstDay() : null);
        this.prevWeek = prevWeek;
        this.nextWeek = nextWeek;
        this.recurringDates = recurringDates != null ? Collections.unmodifiableList(new ArrayList<>(recurringDates)) : Collections.emptyList();
    }

    public BookingCalendarDTO(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked,
                              final WeeklyGrid recurringBooked, final WeeklyGrid effectiveRecurringBooked,
                              final LocalDate currentWeek, final LocalDate prevWeek, final LocalDate nextWeek) {
        this(tutor, availability, booked, recurringBooked, effectiveRecurringBooked, currentWeek, prevWeek, nextWeek, null);
    }

    public BookingCalendarDTO(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked,
                              final WeeklyGrid recurringBooked, final WeeklyGrid effectiveRecurringBooked) {
        this(tutor, availability, booked, recurringBooked, effectiveRecurringBooked, null, null, null);
    }

    public BookingCalendarDTO(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked,
                              final WeeklyGrid recurringBooked) {
        this(tutor, availability, booked, recurringBooked, null, null, null, null);
    }

    public BookingCalendarDTO(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked) {
        this(tutor, availability, booked, null, null, null, null, null);
    }

    public Tutor getTutor() {
        return tutor;
    }

    public WeeklyGrid getAvailability() {
        return availability;
    }

    public WeeklyGrid getBooked() {
        return booked;
    }

    public WeeklyGrid getRecurringBooked() {
        return recurringBooked;
    }

    public WeeklyGrid getEffectiveRecurringBooked() {
        return effectiveRecurringBooked;
    }

    public LocalDate getCurrentWeek() {
        return currentWeek;
    }

    public LocalDate getPrevWeek() {
        return prevWeek;
    }

    public LocalDate getNextWeek() {
        return nextWeek;
    }

    public boolean hasPrevWeek() {
        return prevWeek != null;
    }

    public boolean hasNextWeek() {
        return nextWeek != null;
    }

    public List<LocalDate> getRecurringDates() {
        return recurringDates;
    }
}
