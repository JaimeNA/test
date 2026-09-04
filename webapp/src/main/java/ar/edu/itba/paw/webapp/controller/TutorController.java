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

/**
 * Pantallas del recurso tutor: listado con busqueda ({@code GET /}), detalle
 * ({@code GET /{id}}), reserva ({@code POST /{id}/reservar}) y alta de perfil
 * ({@code GET}/{@code POST /nuevo-tutor}).
 */
@Controller
public class TutorController {

    private static final String NEW_VIEW = "tutor-new";
    private static final String PUBLISH_FORM_ATTRIBUTE = "tutorPublishForm";
    private static final String RESERVATION_FORM_ATTRIBUTE = "reservationForm";

    private final TutorService tutorService;
    private final ReservationService reservationService;
    private final UserService userService;
    private final LanguageNameMatcher languageNameMatcher;

    @Autowired
    public TutorController(final TutorService tutorService, final ReservationService reservationService,
                           final UserService userService,
                           final LanguageNameMatcher languageNameMatcher) {
        this.tutorService = tutorService;
        this.reservationService = reservationService;
        this.userService = userService;
        this.languageNameMatcher = languageNameMatcher;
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

    @RequestMapping("/")
    public ModelAndView tutorList(@ModelAttribute("searchForm") final TutorSearchForm searchForm) {
        final Language queryLanguage = languageNameMatcher.match(searchForm.getQ()).orElse(null);
        final Page<Tutor> tutors = tutorService.search(searchForm.toCriteria(queryLanguage));

        return new ModelAndView("tutores").addObject("tutors", tutors);
    }

    @RequestMapping(value = "/{id:\\d+}", method = RequestMethod.GET)
    public ModelAndView detail(@PathVariable("id") final long id) {
        final Tutor tutor = tutorService.getPublishedById(id);
        final boolean[][] bookedGrid = buildBookedGrid(reservationService.getActiveByTutorId(id));

        return new ModelAndView("tutor-detail")
                .addObject("tutor", tutor)
                .addObject("bookedGrid", bookedGrid);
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
            final boolean[][] bookedGrid = buildBookedGrid(reservationService.getActiveByTutorId(id));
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
            final boolean[][] bookedGrid = buildBookedGrid(reservationService.getActiveByTutorId(id));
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

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.GET)
    public ModelAndView newTutor(@ModelAttribute(PUBLISH_FORM_ATTRIBUTE) final TutorPublishForm form) {
        // The photo limit is defined by the validator: the view shows it and JS
        // warns before uploading, avoiding the magic number in three places.
        return new ModelAndView(NEW_VIEW).addObject("maxPhotoBytes", ProfilePhotoValidator.MAX_BYTES);
    }

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.POST)
    public ModelAndView publish(
            @Valid @ModelAttribute(PUBLISH_FORM_ATTRIBUTE) final TutorPublishForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes
    ) {
        if (errors.hasErrors()) {
            return newTutor(form);
        }

        final Tutor tutor;
        try {
            tutor = tutorService.publish(form.toPublication());
        } catch (final EmailAlreadyRegisteredException e) {
            errors.rejectValue("email", "tutorPublishForm.email.duplicate",
                    "Ya hay una cuenta registrada con ese email.");
            return newTutor(form);
        }

        redirectAttributes.addFlashAttribute("publishedTutorId", tutor.getId());
        redirectAttributes.addFlashAttribute("publishedTutorName", form.getName());
        return new ModelAndView("redirect:/");
    }

    /**
     * Transforma las reservas activas en una grilla semanal {@code [dia][bloque]}
     * de 30 minutos para marcar horarios ocupados en la vista.
     */
    private static boolean[][] buildBookedGrid(final List<Reservation> reservations) {
        final int days = 7;
        final int slotsPerDay = 48;
        final int slotMinutes = 30;
        final boolean[][] grid = new boolean[days][slotsPerDay];
        final ZoneId zone = ZoneId.systemDefault();
        for (final Reservation r : reservations) {
            if (r.getTimeStart() == null || r.getTimeEnd() == null) {
                continue;
            }
            final LocalDateTime localStart = r.getTimeStart().atZoneSameInstant(zone).toLocalDateTime();
            final LocalDateTime localEnd = r.getTimeEnd().atZoneSameInstant(zone).toLocalDateTime();
            final int weekday = localStart.getDayOfWeek().getValue() - 1;
            final int from = (localStart.getHour() * 60 + localStart.getMinute()) / slotMinutes;
            final int to = (localEnd.getHour() * 60 + localEnd.getMinute()) / slotMinutes;
            for (int slot = from; slot < to && slot < slotsPerDay; slot++) {
                grid[weekday][slot] = true;
            }
        }
        return grid;
    }
}
