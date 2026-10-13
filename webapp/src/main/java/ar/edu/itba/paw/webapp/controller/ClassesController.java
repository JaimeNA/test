package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.ReservationWithCounterpart;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.webapp.form.ClassesPageForm;

/**
 * Every class the authenticated user takes part in, on both sides of a
 * booking. One screen for both because a user can be a student and a tutor at
 * the same time, and each half used to live on a different page.
 *
 * <p>Both sides are always loaded: which tabs a user actually gets is decided
 * by the security taglib in the view, never by a role check here (AGENTS.md).
 * For someone who never published a tutor profile the tutor side is simply
 * empty. Each side paginates independently ({@code studentPage}/{@code
 * tutorPage}): switching one tab's page never resets the other.</p>
 */
@Controller
@RequestMapping("/classes")
public class ClassesController {

    private static final String VIEW = "classes";

    private final ReservationService reservationService;

    @Autowired
    public ClassesController(final ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @RequestMapping(method = RequestMethod.GET)
    public ModelAndView classes(
            @RequestParam(name = "tab", defaultValue = "STUDENT") final ClassesTab tab,
            @RequestParam(name = "state", required = false) final ReservationState state,
            @ModelAttribute("pageForm") final ClassesPageForm pageForm,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        final Page<ReservationWithCounterpart> studentClasses = reservationService.getByStudentIdWithTutorName(
                currentUser.getUserId(), pageForm.getStudentPage(), pageForm.getStudentPageSize());
        final Page<ReservationWithCounterpart> tutorClasses = reservationService.getByTutorIdWithStudentName(
                currentUser.getUserId(), pageForm.getTutorPage(), pageForm.getTutorPageSize(), state);

        return new ModelAndView(VIEW)
                .addObject("tab", tab)
                .addObject("tutorState", state)
                .addObject("pageForm", pageForm)
                .addObject("studentClasses", studentClasses)
                .addObject("tutorClasses", tutorClasses);
    }
}
