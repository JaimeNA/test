package ar.edu.itba.paw.webapp.controller;

import java.math.BigDecimal;

import ar.edu.itba.paw.model.Language;

/**
 * One row of a "my classes" tab: a reservation plus what the view needs to
 * paint it (the other party's name, the span already formatted in the
 * agenda's zone) without touching the domain model.
 *
 * <p>Public, unlike the rest of this package's helper classes: the JSP
 * accesses its getters through EL, which resolves them by reflection from
 * outside this package and cannot call a public method on a package-private
 * class.</p>
 */
public class ReservationRow {

    private final long reservationId;
    private final long counterpartId;
    private final String counterpartName;
    private final Language language;
    private final String whenText;
    private final BigDecimal hourlyRate;
    private final BigDecimal hours;
    private final BigDecimal totalPrice;
    private final String currency;
    private final String state;

    ReservationRow(final long reservationId, final long counterpartId, final String counterpartName,
                   final Language language, final String whenText, final BigDecimal hourlyRate,
                   final BigDecimal hours, final BigDecimal totalPrice, final String currency,
                   final String state) {
        this.reservationId = reservationId;
        this.counterpartId = counterpartId;
        this.counterpartName = counterpartName;
        this.language = language;
        this.whenText = whenText;
        this.hourlyRate = hourlyRate;
        this.hours = hours;
        this.totalPrice = totalPrice;
        this.currency = currency;
        this.state = state;
    }

    public long getReservationId() { return reservationId; }
    public long getCounterpartId() { return counterpartId; }
    public String getCounterpartName() { return counterpartName; }
    public Language getLanguage() { return language; }
    public String getWhenText() { return whenText; }
    /** The tutor's rate when the class was booked; shown as the breakdown of the total. */
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public BigDecimal getHours() { return hours; }
    /** What the student pays and the tutor earns: rate times hours. */
    public BigDecimal getTotalPrice() { return totalPrice; }
    public String getCurrency() { return currency; }
    public String getState() { return state; }

    public boolean isPending() { return "PENDING".equals(state); }
    public boolean isConfirmed() { return "CONFIRMED".equals(state); }
}
