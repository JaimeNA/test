package ar.edu.itba.paw.webapp.controller;

import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.model.ReservationRejection;

/**
 * Where a booking attempt lands. The controller and
 * {@link GlobalExceptionHandler} both send the student back to the tutor page,
 * so the path and the flash attribute the view reads are named once here
 * instead of being repeated as literals on either side.
 */
final class ReservationRedirect {

    /** Model attribute the tutor page reads to show why a booking was refused. */
    static final String REJECTION_ATTRIBUTE = "reservationRejection";

    private ReservationRedirect() {
    }

    static ModelAndView toTutor(final long tutorId) {
        return new ModelAndView("redirect:/tutors/" + tutorId);
    }

    static ModelAndView rejected(final long tutorId, final ReservationRejection rejection,
                                 final RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(REJECTION_ATTRIBUTE, rejection);
        return toTutor(tutorId);
    }
}
