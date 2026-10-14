package ar.edu.itba.paw.webapp.controller;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.RecurringReservationService;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.webapp.form.ReservationForm;

@Controller
public class ReservationController {

    /** Flash attribute the classes screen reads to show what just happened. */
    static final String CLASS_ACTION_MESSAGE_ATTRIBUTE = "classActionMessageKey";

    private final ReservationService reservationService;
    private final RecurringReservationService recurringReservationService;
    private final TutorDetailView tutorDetailView;

    @Autowired
    public ReservationController(
            final ReservationService reservationService,
            final RecurringReservationService recurringReservationService,
            final TutorDetailView tutorDetailView
    ) {
        this.reservationService = reservationService;
        this.recurringReservationService = recurringReservationService;
        this.tutorDetailView = tutorDetailView;
    }

    /**
     * Books a class on behalf of the authenticated student. A form that does
     * not validate is answered by drawing the tutor page again rather than by
     * a redirect: the language and the run picked on the grid are kept, and
     * every field shows its own error. Whether a well formed span is bookable
     * at all is decided by the service, and its refusal comes back as a
     * domain exception that {@link GlobalExceptionHandler} turns into a
     * redirect. No email goes out here: the tutor accepts or declines the
     * request from their "my classes" tab.
     *
     * The run travels as blocks of the grid the student saw, which was
     * painted on their own clock; the zone Spring resolved for the request is
     * what turns it back into the instant they meant.
     */
    @PostMapping("/tutors/{id:\\d+}/reserve")
    public ModelAndView reserve(
            @PathVariable("id") final long id,
            @Valid @ModelAttribute(TutorDetailView.RESERVATION_FORM_ATTRIBUTE) final ReservationForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes,
            @ModelAttribute("currentUser") final User currentUser,
            final ZoneId viewerZone
    ) {
        if (errors.hasErrors()) {
            return tutorDetailView.of(id, viewerZone, currentUser, 1);
        }

        final OffsetDateTime startAt = form.startAt(viewerZone);
        final OffsetDateTime endAt = form.endAt(viewerZone);

        if (form.isRecurring()) {
            final short weekday = (short) (startAt.getDayOfWeek().getValue() - 1);
            recurringReservationService.bookRecurringClass(
                    id,
                    currentUser.getUserId(),
                    form.getLanguage(),
                    weekday,
                    startAt.toLocalTime(),
                    endAt.toLocalTime()
            );
            final LocalDate firstClassDate = recurringReservationService.calculateNextFreeClassDate(
                    id,
                    weekday,
                    startAt.toLocalTime(),
                    endAt.toLocalTime(),
                    viewerZone
            );
            final OffsetDateTime firstClassInstant = firstClassDate.atTime(startAt.toLocalTime()).atZone(viewerZone).toOffsetDateTime();
            redirectAttributes.addFlashAttribute("recurringSuccess", true);
            redirectAttributes.addFlashAttribute("recurringFirstClassDate", firstClassInstant);
        } else {
            reservationService.createReservation(
                    id,
                    currentUser.getUserId(),
                    form.getLanguage(),
                    startAt,
                    endAt
            );
            redirectAttributes.addFlashAttribute("reservationSuccess", true);
        }

        return ReservationRedirect.toTutor(id);
    }

    /**
     * Accepts a pending reservation (tutor action). Notifies the student by
     * email, with the tutor's contact details.
     */
    @PostMapping("/reservations/{reservationId:\\d+}/confirm")
    @PreAuthorize("hasPermission(#reservationId, 'reservation', 'tutor')")
    public ModelAndView confirmReservation(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes
    ) {
        reservationService.confirmReservation(reservationId);
        return toTutorClasses(redirectAttributes, "myclasses.action.confirmed");
    }

    /**
     * Declines or cancels a reservation on behalf of the tutor, whether it
     * was still pending or already confirmed. Deletes it and notifies the
     * student by email.
     */
    @PostMapping("/reservations/{reservationId:\\d+}/cancel-tutor")
    @PreAuthorize("hasPermission(#reservationId, 'reservation', 'tutor')")
    public ModelAndView cancelByTutor(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes
    ) {
        reservationService.cancelByTutor(reservationId);
        return toTutorClasses(redirectAttributes, "myclasses.action.cancelled");
    }

    /**
     * Cancels a reservation on behalf of the student, regardless of its
     * state. Deletes it and notifies the tutor by email.
     */
    @PostMapping("/reservations/{reservationId:\\d+}/cancel-student")
    @PreAuthorize("hasPermission(#reservationId, 'reservation', 'student')")
    public ModelAndView cancelByStudent(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes
    ) {
        reservationService.cancelByStudent(reservationId);
        return toClassesTab(redirectAttributes, ClassesTab.STUDENT, "myclasses.action.cancelled");
    }

    @PostMapping("/recurring-reservations/{reservationId:\\d+}/confirm")
    @PreAuthorize("hasPermission(#reservationId, 'recurringReservation', 'tutor')")
    public ModelAndView confirmRecurringReservation(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes
    ) {
        recurringReservationService.confirmReservation(reservationId);
        return toTutorClasses(redirectAttributes, "myclasses.action.confirmed");
    }

    @PostMapping("/recurring-reservations/{reservationId:\\d+}/cancel-tutor")
    @PreAuthorize("hasPermission(#reservationId, 'recurringReservation', 'tutor')")
    public ModelAndView cancelRecurringByTutor(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes
    ) {
        recurringReservationService.cancelByTutor(reservationId);
        return toTutorClasses(redirectAttributes, "myclasses.action.cancelled");
    }

    @PostMapping("/recurring-reservations/{reservationId:\\d+}/cancel-student")
    @PreAuthorize("hasPermission(#reservationId, 'recurringReservation', 'student')")
    public ModelAndView cancelRecurringByStudent(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes
    ) {
        recurringReservationService.cancelByStudent(reservationId);
        return toClassesTab(redirectAttributes, ClassesTab.STUDENT, "myclasses.action.cancelled");
    }

    private static ModelAndView toTutorClasses(final RedirectAttributes redirectAttributes, final String messageKey) {
        return toClassesTab(redirectAttributes, ClassesTab.TUTOR, messageKey);
    }

    /**
     * Back to the side of the classes screen the action was taken from: a
     * tutor who just accepted a class keeps looking at the classes booked with
     * them, not at the ones they booked themselves. The tab travels in the URL
     * (not as a flash attribute) so that reloading the page, or sharing it,
     * still lands on the same side.
     */
    private static ModelAndView toClassesTab(final RedirectAttributes redirectAttributes, final ClassesTab tab,
                                              final String messageKey) {
        redirectAttributes.addFlashAttribute(CLASS_ACTION_MESSAGE_ATTRIBUTE, messageKey);
        return new ModelAndView("redirect:/classes?tab=" + tab);
    }
}
