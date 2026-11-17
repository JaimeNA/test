package ar.edu.itba.paw.services;

import java.time.YearMonth;
import java.time.ZoneId;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.CalendarMonthDTO;

public interface CalendarService {

    /** How many reservations each calendar query loads per page. */
    int CALENDAR_PAGE_SIZE = 200;

    /**
     * The classes of a user falling on the given month read in {@code zone}: single reservations plus
     * every occurrence of their weekly series. A null {@code role} or {@code state} means all.
     */
    CalendarMonthDTO getMonth(User user, YearMonth month, ZoneId zone, CalendarRole role, ReservationState state);
}
