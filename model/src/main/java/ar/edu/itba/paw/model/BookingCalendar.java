package ar.edu.itba.paw.model;

/**
 * What the tutor page paints: the tutor, the agenda they published and the
 * hours already taken by single and recurring classes, both grids read on the
 * viewer's clock for the same seven days.
 */
public final class BookingCalendar {

    private final Tutor tutor;
    private final WeeklyGrid availability;
    private final WeeklyGrid booked;
    private final WeeklyGrid recurringBooked;
    private final WeeklyGrid effectiveRecurringBooked;

    public BookingCalendar(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked,
                           final WeeklyGrid recurringBooked, final WeeklyGrid effectiveRecurringBooked) {
        this.tutor = tutor;
        this.availability = availability;
        this.booked = booked;
        this.recurringBooked = recurringBooked;
        this.effectiveRecurringBooked = effectiveRecurringBooked;
    }

    public BookingCalendar(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked,
                           final WeeklyGrid recurringBooked) {
        this(tutor, availability, booked, recurringBooked, null);
    }

    public BookingCalendar(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked) {
        this(tutor, availability, booked, null, null);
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
}
