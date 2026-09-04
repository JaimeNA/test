package ar.edu.itba.paw.webapp.controller;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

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

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.form.ReservationForm;
import ar.edu.itba.paw.webapp.form.TutorPublishForm;
import ar.edu.itba.paw.webapp.form.TutorSearchForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;

@Controller
public class ReservationController {

    private static final String RESERVATION_FORM_ATTRIBUTE = "reservationForm";

    private final TutorService tutorService;
    private final ReservationService reservationService;
    private final UserService userService;

    @Autowired
    public ReservationController(final TutorService tutorService, final ReservationService reservationService,
                           final UserService userService) {
        this.tutorService = tutorService;
        this.reservationService = reservationService;
        this.userService = userService;
    }

    @ModelAttribute("allLanguages")
    public Language[] allLanguages() {
        return Language.values();
    }

    @ModelAttribute("allLevels")
    public ProficiencyLevel[] allLevels() {
        return ProficiencyLevel.values();
    }

    @ModelAttribute("allModalities")
    public Modality[] allModalities() {
        return Modality.values();
    }

    @ModelAttribute("allBands")
    public TimeBand[] allBands() {
        return TimeBand.values();
    }

    @ModelAttribute("allSortFields")
    public TutorSortField[] allSortFields() {
        return TutorSortField.values();
    }

    @RequestMapping(value = "/{id:\\d+}/reservar", method = RequestMethod.POST)
    public ModelAndView reserve(
            @PathVariable("id") final long id,
            @Valid @ModelAttribute(RESERVATION_FORM_ATTRIBUTE) final ReservationForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes
    ) {
        if (errors.hasErrors()) {
            final Tutor tutor = tutorService.getPublishedById(id);
            final boolean[][] bookedGrid = reservationService.getBookedGridByTutorId(id);
            return new ModelAndView("tutor-detail")
                    .addObject("tutor", tutor)
                    .addObject("bookedGrid", bookedGrid);
        }

        final OffsetDateTime start = form.getStartDateTime().atZone(ZoneId.systemDefault()).toOffsetDateTime();
        final OffsetDateTime end = form.getEndDateTime().atZone(ZoneId.systemDefault()).toOffsetDateTime();

        try {
            reservationService.createReservation(
                    id,
                    form.getStudentEmail(),
                    form.getStudentName(),
                    form.getLanguage(),
                    start,
                    end
            );
        } catch (final ReservationConflictException e) {
            errors.reject("reservationForm.conflict", "El horario seleccionado ya se encuentra reservado.");
            final Tutor tutor = tutorService.getPublishedById(id);
            final boolean[][] bookedGrid = reservationService.getBookedGridByTutorId(id);
            return new ModelAndView("tutor-detail")
                    .addObject("tutor", tutor)
                    .addObject("bookedGrid", bookedGrid);
        }

        redirectAttributes.addFlashAttribute("reservationSuccess", true);
        return new ModelAndView("redirect:/" + id);
    }

    /**
     * Confirms a pending reservation (tutor action). Notifies the student by email.
     * No auth check for now; Spring Security will own this endpoint once authentication is implemented.
     */
    @RequestMapping(value = "/reservations/{reservationId:\\d+}/confirm", method = RequestMethod.GET)
    public ModelAndView confirmReservation(
            @PathVariable("reservationId") final long reservationId
    ) {
        final Reservation reservation = reservationService.confirmReservation(reservationId);
        final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
        final ar.edu.itba.paw.model.User student = userService.findById(reservation.getStudentId())
                .orElseThrow(() -> new ar.edu.itba.paw.model.exceptions.ReservationNotFoundException(reservationId));

        final ModelAndView mav = new ModelAndView("reservation-result");
        mav.addObject("action", "confirmed");
        mav.addObject("tutorName", tutor.getUser().getName());
        mav.addObject("studentName", student.getName());
        return mav;
    }

    /**
     * Cancels a reservation on behalf of the tutor. Notifies the student by email.
     * No auth check for now; Spring Security will own this endpoint once authentication is implemented.
     */
    @RequestMapping(value = "/reservations/{reservationId:\\d+}/cancel-tutor", method = RequestMethod.GET)
    public ModelAndView cancelByTutor(
            @PathVariable("reservationId") final long reservationId
    ) {
        final Reservation reservation = reservationService.cancelByTutor(reservationId);
        final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
        final ar.edu.itba.paw.model.User student = userService.findById(reservation.getStudentId())
                .orElseThrow(() -> new ar.edu.itba.paw.model.exceptions.ReservationNotFoundException(reservationId));

        final ModelAndView mav = new ModelAndView("reservation-result");
        mav.addObject("action", "cancelled");
        mav.addObject("tutorName", tutor.getUser().getName());
        mav.addObject("studentName", student.getName());
        return mav;
    }

    /**
     * Cancels a reservation on behalf of the student. Notifies the tutor by email.
     * No auth check for now; Spring Security will own this endpoint once authentication is implemented.
     */
    @RequestMapping(value = "/reservations/{reservationId:\\d+}/cancel-student", method = RequestMethod.GET)
    public ModelAndView cancelByStudent(
            @PathVariable("reservationId") final long reservationId
    ) {
        final Reservation reservation = reservationService.cancelByStudent(reservationId);
        final Tutor tutor = tutorService.getPublishedById(reservation.getTutorId());
        final ar.edu.itba.paw.model.User student = userService.findById(reservation.getStudentId())
                .orElseThrow(() -> new ar.edu.itba.paw.model.exceptions.ReservationNotFoundException(reservationId));

        final ModelAndView mav = new ModelAndView("reservation-result");
        mav.addObject("action", "cancelled");
        mav.addObject("tutorName", tutor.getUser().getName());
        mav.addObject("studentName", student.getName());
        return mav;
    }
}
