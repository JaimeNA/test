package ar.edu.itba.paw.webapp.controller;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.form.ReservationForm;

@Controller
public class ReservationController {

    private final TutorService tutorService;
    private final ReservationService reservationService;
    private final UserService userService;
    private final TutorDetailView tutorDetailView;

    @Autowired
    public ReservationController(final TutorService tutorService, final ReservationService reservationService,
                           final UserService userService, final TutorDetailView tutorDetailView) {
        this.tutorService = tutorService;
        this.reservationService = reservationService;
        this.userService = userService;
        this.tutorDetailView = tutorDetailView;
    }

    /**
     * Books a class. A form that does not validate is answered by drawing the
     * tutor page again rather than by a redirect: the student keeps the email,
     * the name, the language and the run they had picked on the grid, and every
     * field shows its own error. Whether a well formed span is bookable at all
     * is decided by the service, and its refusal comes back as a domain
     * exception that {@link GlobalExceptionHandler} turns into a redirect.
     */
    @RequestMapping(value = "/tutors/{id:\\d+}/reservar", method = RequestMethod.POST)
    public ModelAndView reserve(
            @PathVariable("id") final long id,
            @Valid @ModelAttribute(TutorDetailView.RESERVATION_FORM_ATTRIBUTE) final ReservationForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes
    ) {
        if (errors.hasErrors()) {
            return tutorDetailView.of(id);
        }

        reservationService.createReservation(
                id,
                form.getStudentEmail(),
                form.getStudentName(),
                form.getLanguage(),
                form.getStartDateTime(),
                form.getEndDateTime()
        );

        redirectAttributes.addFlashAttribute("reservationSuccess", true);
        return ReservationRedirect.toTutor(id);
    }

    /**
     * Confirms a pending reservation (tutor action). Notifies the student by email.
     * No auth check for now; Spring Security will own this endpoint once authentication is implemented.
     */
    @RequestMapping(value = "/reservations/{reservationId:\\d+}/confirm", method = RequestMethod.GET)
    public ModelAndView confirmReservation(
            @PathVariable("reservationId") final long reservationId
    ) {
        return resultView("confirmed", reservationService.confirmReservation(reservationId));
    }

    /**
     * Cancels a reservation on behalf of the tutor. Notifies the student by email.
     * No auth check for now; Spring Security will own this endpoint once authentication is implemented.
     */
    @RequestMapping(value = "/reservations/{reservationId:\\d+}/cancel-tutor", method = RequestMethod.GET)
    public ModelAndView cancelByTutor(
            @PathVariable("reservationId") final long reservationId
    ) {
        return resultView("cancelled", reservationService.cancelByTutor(reservationId));
    }

    /**
     * Cancels a reservation on behalf of the student. Notifies the tutor by email.
     * No auth check for now; Spring Security will own this endpoint once authentication is implemented.
     */
    @RequestMapping(value = "/reservations/{reservationId:\\d+}/cancel-student", method = RequestMethod.GET)
    public ModelAndView cancelByStudent(
            @PathVariable("reservationId") final long reservationId
    ) {
        return resultView("cancelled", reservationService.cancelByStudent(reservationId));
    }

    private ModelAndView resultView(final String action, final Reservation reservation) {
        final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
        final User student = userService.findById(reservation.getStudentId())
                .orElseThrow(() -> new ReservationNotFoundException(reservation.getReservationId()));

        return new ModelAndView("reservation-result")
                .addObject("action", action)
                .addObject("tutorName", tutor.getUser().getName())
                .addObject("studentName", student.getName());
    }
}
