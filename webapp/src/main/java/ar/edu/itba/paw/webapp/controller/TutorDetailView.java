package ar.edu.itba.paw.webapp.controller;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.TutorService;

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

    private final TutorService tutorService;
    private final ReservationService reservationService;

    @Autowired
    TutorDetailView(final TutorService tutorService, final ReservationService reservationService) {
        this.tutorService = tutorService;
        this.reservationService = reservationService;
    }

    /**
     * Both grids are drawn on the viewer's clock, for the seven days that
     * start tomorrow (the viewer's tomorrow): nothing of today is offered, so
     * a block on the page is never one that has already gone by.
     */
    ModelAndView of(final long tutorId, final ZoneId viewerZone) {//VARIAS LLAMADAS A SERVICE PARA HACER UNA VISTA
        final Tutor tutor = tutorService.getPublishedById(tutorId);
        final LocalDate firstDay = LocalDate.now(viewerZone).plusDays(1);
        return new ModelAndView(VIEW_NAME)
                .addObject("tutor", tutor)
                .addObject(AVAILABILITY_ATTRIBUTE, tutor.agendaFor(viewerZone, firstDay))
                .addObject(BOOKED_ATTRIBUTE, reservationService.getBookedGrid(tutorId, viewerZone, firstDay));
    }
}
