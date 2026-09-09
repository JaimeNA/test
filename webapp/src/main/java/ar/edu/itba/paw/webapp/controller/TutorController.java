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

import java.util.List;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.services.NeighborhoodService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.form.ReservationForm;
import ar.edu.itba.paw.webapp.form.TutorPublishForm;
import ar.edu.itba.paw.webapp.form.TutorSearchForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;

@Controller
public class TutorController {

    private static final String NEW_VIEW = "tutor-new";
    private static final String PUBLISH_FORM_ATTRIBUTE = "tutorPublishForm";

    private final TutorService tutorService;
    private final TutorDetailView tutorDetailView;
    private final LanguageNameMatcher languageNameMatcher;
    private final NeighborhoodService neighborhoodService;

    @Autowired
    public TutorController(final TutorService tutorService, final TutorDetailView tutorDetailView,
                           final LanguageNameMatcher languageNameMatcher,
                           final NeighborhoodService neighborhoodService) {
        this.tutorService = tutorService;
        this.tutorDetailView = tutorDetailView;
        this.languageNameMatcher = languageNameMatcher;
        this.neighborhoodService = neighborhoodService;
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

    @ModelAttribute("allNeighborhoods")
    public List<Neighborhood> allNeighborhoods() {
        return neighborhoodService.listAll();
    }

    @RequestMapping("/")
    public ModelAndView tutorList(@ModelAttribute("searchForm") final TutorSearchForm searchForm) {
        final Language queryLanguage = languageNameMatcher.match(searchForm.getQ()).orElse(null);
        final Page<Tutor> tutors = tutorService.search(searchForm.toCriteria(queryLanguage));

        return new ModelAndView("tutores").addObject("tutors", tutors);
    }

    /**
     * The tutor profile. The empty booking form travels with it so the page can
     * bind the enrollment fields; a submission that comes back rejected reaches
     * the same view with the student's own values in it.
     */
    @RequestMapping(value = "/tutors/{id:\\d+}", method = RequestMethod.GET)
    public ModelAndView detail(
            @PathVariable("id") final long id,
            @ModelAttribute(TutorDetailView.RESERVATION_FORM_ATTRIBUTE) final ReservationForm reservationForm
    ) {
        return tutorDetailView.of(id);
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


}
