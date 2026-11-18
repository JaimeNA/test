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
import org.springframework.web.util.UriComponentsBuilder;

import ar.edu.itba.paw.model.dto.ClassesTabDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.RecurringReservationService;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.form.CalendarReturnForm;
import ar.edu.itba.paw.webapp.form.ClassInfoForm;
import ar.edu.itba.paw.webapp.form.ReservationForm;

@Controller
public class ReservationController {

    /** Flash attribute the classes screen reads to show what just happened. */
    static final String CLASS_ACTION_MESSAGE_ATTRIBUTE = "classActionMessageKey";
    static final String CLASS_ACTION_ERROR_ATTRIBUTE = "classActionErrorKey";

    private final ReservationService reservationService;
    private final RecurringReservationService recurringReservationService;
    private final TutorService tutorService;
    private final TutorDetailView tutorDetailView;

    @Autowired
    public ReservationController(
            final ReservationService reservationService,
            final RecurringReservationService recurringReservationService,
            final TutorService tutorService,
            final TutorDetailView tutorDetailView
    ) {
        this.reservationService = reservationService;
        this.recurringReservationService = recurringReservationService;
        this.tutorService = tutorService;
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
            return tutorDetailView.of(id, viewerZone, currentUser, 1, form.getDate());
        }

        final OffsetDateTime startAt = form.startAt(viewerZone);
        final OffsetDateTime endAt = form.endAt(viewerZone);

        if (form.isRecurring()) {
            final RecurringReservation recurring = recurringReservationService.bookRecurringClass(
                    id,
                    currentUser,
                    form.getLanguage(),
                    startAt,
                    endAt
            );
            redirectAttributes.addFlashAttribute("recurringSuccess", true);
            redirectAttributes.addFlashAttribute("recurringFirstClassDate", recurring.getFirstClassStartInstant());
        } else {
            reservationService.createReservation(
                    id,
                    currentUser,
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
            final RedirectAttributes redirectAttributes,
            @ModelAttribute final CalendarReturnForm returnForm
    ) {
        reservationService.confirmReservation(reservationId);
        return afterAction(redirectAttributes, ClassesTabDTO.TUTOR, "myclasses.action.confirmed", returnForm);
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
            final RedirectAttributes redirectAttributes,
            @ModelAttribute final CalendarReturnForm returnForm
    ) {
        reservationService.cancelByTutor(reservationId);
        return afterAction(redirectAttributes, ClassesTabDTO.TUTOR, "myclasses.action.cancelled", returnForm);
    }

    /**
     * Cancels a reservation on behalf of the student, regardless of its
     * state. Deletes it and notifies the tutor by email.
     */
    @PostMapping("/reservations/{reservationId:\\d+}/cancel-student")
    @PreAuthorize("hasPermission(#reservationId, 'reservation', 'student')")
    public ModelAndView cancelByStudent(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes,
            @ModelAttribute final CalendarReturnForm returnForm
    ) {
        reservationService.cancelByStudent(reservationId);
        return afterAction(redirectAttributes, ClassesTabDTO.STUDENT, "myclasses.action.cancelled", returnForm);
    }

    @PostMapping("/recurring-reservations/{reservationId:\\d+}/confirm")
    @PreAuthorize("hasPermission(#reservationId, 'recurringReservation', 'tutor')")
    public ModelAndView confirmRecurringReservation(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes,
            @ModelAttribute final CalendarReturnForm returnForm
    ) {
        recurringReservationService.confirmReservation(reservationId);
        return afterAction(redirectAttributes, ClassesTabDTO.TUTOR, "myclasses.action.confirmed", returnForm);
    }

    @PostMapping("/recurring-reservations/{reservationId:\\d+}/cancel-tutor")
    @PreAuthorize("hasPermission(#reservationId, 'recurringReservation', 'tutor')")
    public ModelAndView cancelRecurringByTutor(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes,
            @ModelAttribute final CalendarReturnForm returnForm
    ) {
        recurringReservationService.cancelByTutor(reservationId);
        return afterAction(redirectAttributes, ClassesTabDTO.TUTOR, "myclasses.action.cancelled", returnForm);
    }

    @PostMapping("/recurring-reservations/{reservationId:\\d+}/cancel-student")
    @PreAuthorize("hasPermission(#reservationId, 'recurringReservation', 'student')")
    public ModelAndView cancelRecurringByStudent(
            @PathVariable("reservationId") final long reservationId,
            final RedirectAttributes redirectAttributes,
            @ModelAttribute final CalendarReturnForm returnForm
    ) {
        recurringReservationService.cancelByStudent(reservationId);
        return afterAction(redirectAttributes, ClassesTabDTO.STUDENT, "myclasses.action.cancelled", returnForm);
    }

    @PostMapping("/reservations/{reservationId:\\d+}/class-info")
    @PreAuthorize("hasPermission(#reservationId, 'reservation', 'tutor')")
    public ModelAndView updateReservationClassInfo(
            @PathVariable("reservationId") final long reservationId,
            @Valid @ModelAttribute final ClassInfoForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes
    ) {
        if (errors.hasErrors()) {
            redirectAttributes.addFlashAttribute(CLASS_ACTION_ERROR_ATTRIBUTE, "myclasses.action.classInfoInvalid");
        } else {
            reservationService.updateClassInfo(reservationId, form.getClassInfo());
            redirectAttributes.addFlashAttribute(CLASS_ACTION_MESSAGE_ATTRIBUTE, "myclasses.action.classInfoUpdated");
        }
        return new ModelAndView("redirect:/classes?tab=TUTOR#counterpart-res-" + reservationId);
    }

    @PostMapping("/recurring-reservations/{reservationId:\\d+}/class-info")
    @PreAuthorize("hasPermission(#reservationId, 'recurringReservation', 'tutor')")
    public ModelAndView updateRecurringReservationClassInfo(
            @PathVariable("reservationId") final long reservationId,
            @Valid @ModelAttribute final ClassInfoForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes
    ) {
        if (errors.hasErrors()) {
            redirectAttributes.addFlashAttribute(CLASS_ACTION_ERROR_ATTRIBUTE, "myclasses.action.classInfoInvalid");
        } else {
            recurringReservationService.updateClassInfo(reservationId, form.getClassInfo());
            redirectAttributes.addFlashAttribute(CLASS_ACTION_MESSAGE_ATTRIBUTE, "myclasses.action.classInfoUpdated");
        }
        return new ModelAndView("redirect:/classes?tab=TUTOR#counterpart-rec-" + reservationId);
    }

    /**
     * Back to where the action was taken from. From the calendar (the form
     * carries a month) that is the same month with its filters; otherwise the
     * side of the classes screen: a tutor who just accepted a class keeps
     * looking at the classes booked with them, not at the ones they booked
     * themselves. Either way the place travels in the URL (not as a flash
     * attribute) so that reloading the page, or sharing it, still lands on
     * the same view.
     */
    private static ModelAndView afterAction(final RedirectAttributes redirectAttributes, final ClassesTabDTO tab,
                                            final String messageKey, final CalendarReturnForm returnForm) {
        redirectAttributes.addFlashAttribute(CLASS_ACTION_MESSAGE_ATTRIBUTE, messageKey);
        if (returnForm.getMonth() == null) {
            return new ModelAndView("redirect:/classes?tab=" + tab);
        }
        final UriComponentsBuilder target = UriComponentsBuilder.fromPath("/calendar")
                .queryParam("month", returnForm.getMonth());
        if (returnForm.getState() != null) {
            target.queryParam("state", returnForm.getState());
        }
        if (returnForm.getRole() != null) {
            target.queryParam("role", returnForm.getRole());
        }
        return new ModelAndView("redirect:" + target.build().toUriString());
    }
}
