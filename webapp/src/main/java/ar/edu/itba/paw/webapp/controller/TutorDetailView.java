package ar.edu.itba.paw.webapp.controller;

import java.time.OffsetDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.TimeSlot;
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

    /** Model attribute the booking script reads the agenda's offset from. */
    static final String AGENDA_ZONE_OFFSET_ATTRIBUTE = "agendaZoneOffset";

    private static final String VIEW_NAME = "tutor-detail";

    private final TutorService tutorService;
    private final ReservationService reservationService;

    @Autowired
    TutorDetailView(final TutorService tutorService, final ReservationService reservationService) {
        this.tutorService = tutorService;
        this.reservationService = reservationService;
    }

    ModelAndView of(final long tutorId) {
        return new ModelAndView(VIEW_NAME)
                .addObject("tutor", tutorService.getPublishedById(tutorId))
                .addObject("bookedGrid", reservationService.getBookedGridByTutorId(tutorId))
                // The grid is drawn in the wall clock of the agenda: the page
                // hands its offset to the script that fills the booking form,
                // so what travels is the instant of the block that was clicked.
                .addObject(AGENDA_ZONE_OFFSET_ATTRIBUTE, agendaZoneOffset());
    }

    private static String agendaZoneOffset() {
        return OffsetDateTime.now(TimeSlot.AGENDA_ZONE).getOffset().getId();
    }
}
