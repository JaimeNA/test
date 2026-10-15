package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.dto.ReservationWithCounterpartDTO;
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
    private final ar.edu.itba.paw.services.RecurringReservationService recurringReservationService;

    @Autowired
    public ClassesController(final ReservationService reservationService,
                             final ar.edu.itba.paw.services.RecurringReservationService recurringReservationService) {
        this.reservationService = reservationService;
        this.recurringReservationService = recurringReservationService;
    }

    @RequestMapping(method = RequestMethod.GET)
    public ModelAndView classes(
            @RequestParam(name = "tab", defaultValue = "STUDENT") final ClassesTab tab,
            @RequestParam(name = "state", required = false) final ReservationState state,
            @ModelAttribute("pageForm") final ClassesPageForm pageForm,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        final PageDTO<ReservationWithCounterpartDTO> studentClasses = reservationService.getByStudentIdWithTutorName(
                currentUser.getUserId(), pageForm.getStudentPage(), pageForm.getStudentPageSize());
        final PageDTO<ReservationWithCounterpartDTO> tutorClasses = reservationService.getByTutorIdWithStudentName(
                currentUser.getUserId(), pageForm.getTutorPage(), pageForm.getTutorPageSize(), state);

        final PageDTO<ar.edu.itba.paw.model.RecurringReservationWithCounterpart> studentRecurringClasses =
                recurringReservationService.getByStudentIdWithTutorName(
                        currentUser.getUserId(), 1, 50);
        final PageDTO<ar.edu.itba.paw.model.RecurringReservationWithCounterpart> tutorRecurringClasses =
                recurringReservationService.getByTutorIdWithStudentName(
                        currentUser.getUserId(), 1, 50);

        return new ModelAndView(VIEW)
                .addObject("tab", tab)
                .addObject("tutorState", state)
                .addObject("pageForm", pageForm)
                .addObject("studentClasses", studentClasses)
                .addObject("tutorClasses", tutorClasses)
                .addObject("studentRecurringClasses", studentRecurringClasses)
                .addObject("tutorRecurringClasses", tutorRecurringClasses);
    }
}
