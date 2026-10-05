package ar.edu.itba.paw.model;

/**
 * What the tutor page paints: the tutor, the agenda they published and the
 * hours already taken, both grids read on the viewer's clock for the same
 * seven days.
 */
public final class BookingCalendar {

    private final Tutor tutor;
    private final WeeklyGrid availability;
    private final WeeklyGrid booked;

    public BookingCalendar(final Tutor tutor, final WeeklyGrid availability, final WeeklyGrid booked) {
        this.tutor = tutor;
        this.availability = availability;
        this.booked = booked;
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
}
