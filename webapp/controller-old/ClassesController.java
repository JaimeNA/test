package ar.edu.itba.paw.webapp.controller;

import java.util.List;
import java.util.Map;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ClassesTabDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.RecurringReservationService;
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
    private final RecurringReservationService recurringReservationService;

    @Autowired
    public ClassesController(final ReservationService reservationService,
                             final RecurringReservationService recurringReservationService) {
        this.reservationService = reservationService;
        this.recurringReservationService = recurringReservationService;
    }

    @RequestMapping(method = RequestMethod.GET)
    public ModelAndView classes(
            @RequestParam(name = "tab", defaultValue = "STUDENT") final ClassesTabDTO tab,
            @RequestParam(name = "state", required = false) final ReservationState state,
            @Valid @ModelAttribute("pageForm") final ClassesPageForm pageForm,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        final PageDTO<Reservation> studentClasses = reservationService.getByStudent(
                currentUser, pageForm.getStudentPage(), pageForm.getStudentPageSize());
        final PageDTO<Reservation> tutorClasses = reservationService.getByTutor(
                currentUser, pageForm.getTutorPage(), pageForm.getTutorPageSize(), state);

        final PageDTO<RecurringReservation> studentRecurringClasses =
                recurringReservationService.getByStudent(
                        currentUser,
                        pageForm.getStudentRecurringPage(),
                        pageForm.getStudentRecurringPageSize());

        final PageDTO<RecurringReservation> tutorRecurringClasses =
                recurringReservationService.getByTutor(
                        currentUser,
                        pageForm.getTutorRecurringPage(),
                        pageForm.getTutorRecurringPageSize());

        final Map<Long, List<Reservation>> recurringConflicts =
                recurringReservationService.getPendingConflictsForTutor(currentUser, null);

        return new ModelAndView(VIEW)
                .addObject("tab", tab)
                .addObject("tutorState", state)
                .addObject("pageForm", pageForm)
                .addObject("studentClasses", studentClasses)
                .addObject("tutorClasses", tutorClasses)
                .addObject("studentRecurringClasses", studentRecurringClasses)
                .addObject("tutorRecurringClasses", tutorRecurringClasses)
                .addObject("recurringConflicts", recurringConflicts);
    }
}
