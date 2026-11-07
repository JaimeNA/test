package ar.edu.itba.paw.services;

import java.time.YearMonth;
import java.time.ZoneId;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.dto.CalendarMonthDTO;

public interface CalendarService {

    /**
     * The classes of a user falling on the given month read in {@code zone}: single reservations plus
     * every occurrence of their weekly series. A null {@code role} or {@code state} means all.
     *
     * @throws ar.edu.itba.paw.model.exceptions.UserNotFoundException if the user does not exist.
     */
    CalendarMonthDTO getMonth(long userId, YearMonth month, ZoneId zone, CalendarRole role, ReservationState state);
}
