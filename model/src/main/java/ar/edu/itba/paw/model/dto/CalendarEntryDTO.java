package ar.edu.itba.paw.model.dto;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;

/**
 * One class on the calendar: a single reservation or one dated occurrence of a weekly
 * series. Exactly one of {@code reservation} and {@code recurring} is not null.
 */
public class CalendarEntryDTO {

    private final CalendarRole role;
    private final OffsetDateTime start;
    private final OffsetDateTime end;
    private final Reservation reservation;
    private final RecurringReservation recurring;

    public CalendarEntryDTO(final CalendarRole role, final OffsetDateTime start, final OffsetDateTime end,
                            final Reservation reservation, final RecurringReservation recurring) {
        this.role = role;
        this.start = start;
        this.end = end;
        this.reservation = reservation;
        this.recurring = recurring;
    }

    public CalendarRole getRole() { return role; }
    public OffsetDateTime getStart() { return start; }
    public OffsetDateTime getEnd() { return end; }
    public Reservation getReservation() { return reservation; }
    public RecurringReservation getRecurring() { return recurring; }

    public boolean isRecurring() { return recurring != null; }

    public ReservationState getState() {
        return isRecurring() ? recurring.getState() : reservation.getState();
    }

    public Language getLanguage() {
        return isRecurring() ? recurring.getLanguage() : reservation.getLanguage();
    }

    public Tutor getTutor() {
        return isRecurring() ? recurring.getTutor() : reservation.getTutor();
    }

    public User getStudent() {
        return isRecurring() ? recurring.getStudent() : reservation.getStudent();
    }

    public long getDurationMinutes() {
        return Duration.between(start, end).toMinutes();
    }

    /** The id of the reservation or weekly series this entry comes from: what the POSTs and the conflicts map use. */
    public long getSourceId() {
        return isRecurring() ? recurring.getRecurringReservationId() : reservation.getReservationId();
    }

    public BigDecimal getPrice() {
        return isRecurring() ? recurring.getPrice() : reservation.getPrice();
    }

    public BigDecimal getTotalPrice() {
        return isRecurring() ? recurring.getTotalPrice() : reservation.getTotalPrice();
    }

    /** When an unanswered single request expires; null otherwise (weekly series are never swept). */
    public OffsetDateTime getExpiresAt() {
        return !isRecurring() && reservation.getState() == ReservationState.PENDING
                ? reservation.getCreatedAt().plusHours(Reservation.PENDING_EXPIRATION_HOURS)
                : null;
    }
}
