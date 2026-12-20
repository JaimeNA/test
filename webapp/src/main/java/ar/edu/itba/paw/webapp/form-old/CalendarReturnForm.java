package ar.edu.itba.paw.webapp.form;

import java.time.YearMonth;

import org.springframework.format.annotation.DateTimeFormat;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;

/**
 * Where a class action taken from the calendar sends the user back to: the
 * month and filters they were looking at. A missing month means the action
 * was taken from the classes screen instead. Spring converts the fields, so
 * a malformed value is a 400 before the handler runs.
 */
public class CalendarReturnForm {

    @DateTimeFormat(pattern = "yyyy-MM")
    private YearMonth month;
    private ReservationState state;
    private CalendarRole role;

    public YearMonth getMonth() { return month; }
    public void setMonth(final YearMonth month) { this.month = month; }

    public ReservationState getState() { return state; }
    public void setState(final ReservationState state) { this.state = state; }

    public CalendarRole getRole() { return role; }
    public void setRole(final CalendarRole role) { this.role = role; }
}
