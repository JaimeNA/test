package ar.edu.itba.paw.webapp.controller;

import java.time.YearMonth;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.CalendarMonthDTO;
import ar.edu.itba.paw.services.CalendarService;

/**
 * Month calendar of the authenticated user's classes. {@code /calendar} draws
 * the whole page; {@code /calendar/month} draws only the month fragment so the
 * page can swap it when navigating between months.
 */
@Controller
public class CalendarController {

    private static final String PAGE_VIEW = "calendar";
    private static final String MONTH_VIEW = "calendar-month";

    private final CalendarService calendarService;

    @Autowired
    public CalendarController(final CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    @GetMapping("/calendar")
    public ModelAndView calendar(
            @RequestParam(name = "month", required = false) @DateTimeFormat(pattern = "yyyy-MM") final YearMonth month,
            @RequestParam(name = "state", required = false) final ReservationState state,
            @RequestParam(name = "role", required = false) final CalendarRole role,
            @ModelAttribute("currentUser") final User currentUser,
            final ZoneId viewerZone
    ) {
        return monthView(PAGE_VIEW, month, state, role, currentUser, viewerZone);
    }

    @GetMapping("/calendar/month")
    public ModelAndView calendarMonth(
            @RequestParam(name = "month", required = false) @DateTimeFormat(pattern = "yyyy-MM") final YearMonth month,
            @RequestParam(name = "state", required = false) final ReservationState state,
            @RequestParam(name = "role", required = false) final CalendarRole role,
            @ModelAttribute("currentUser") final User currentUser,
            final ZoneId viewerZone
    ) {
        return monthView(MONTH_VIEW, month, state, role, currentUser, viewerZone);
    }

    private ModelAndView monthView(final String view, final YearMonth requestedMonth, final ReservationState state,
                                   final CalendarRole role, final User currentUser, final ZoneId viewerZone) {
        final YearMonth month = requestedMonth != null ? requestedMonth : YearMonth.now(viewerZone);
        final CalendarMonthDTO calendarMonth =
                calendarService.getMonth(currentUser.getUserId(), month, viewerZone, role, state);

        return new ModelAndView(view)
                .addObject("calendarMonth", calendarMonth)
                .addObject("previousMonth", month.minusMonths(1))
                .addObject("nextMonth", month.plusMonths(1))
                .addObject("state", state)
                .addObject("role", role);
    }
}
