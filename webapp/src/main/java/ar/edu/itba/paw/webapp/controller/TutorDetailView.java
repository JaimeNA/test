package ar.edu.itba.paw.webapp.controller;

import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.BookingCalendar;
import ar.edu.itba.paw.services.ReservationService;

/**
 * The tutor page. Two handlers render it -- the GET of the profile and a
 * booking whose form did not validate -- so what the view needs is assembled
 * here once instead of on both sides.
 */
@Component
class TutorDetailView {

    /** Model attribute the booking form on the page binds to. */
    static final String RESERVATION_FORM_ATTRIBUTE = "reservationForm";

    /** The tutor's agenda, projected onto the days the page shows, in the viewer's zone. */
    static final String AVAILABILITY_ATTRIBUTE = "availability";

    /** The hours already taken on those same days, in the viewer's zone. */
    static final String BOOKED_ATTRIBUTE = "booked";

    private static final String VIEW_NAME = "tutor-detail";

    private final ReservationService reservationService;

    @Autowired
    TutorDetailView(final ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** Which days the grids cover is the service's call, not this view's. */
    ModelAndView of(final long tutorId, final ZoneId viewerZone) {
        final BookingCalendar calendar = reservationService.getBookingCalendar(tutorId, viewerZone);
        return new ModelAndView(VIEW_NAME)
                .addObject("tutor", calendar.getTutor())
                .addObject(AVAILABILITY_ATTRIBUTE, calendar.getAvailability())
                .addObject(BOOKED_ATTRIBUTE, calendar.getBooked());
    }
}
