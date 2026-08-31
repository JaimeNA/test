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

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.form.TutorPublishForm;
import ar.edu.itba.paw.webapp.form.TutorSearchForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;

/**
 * Pantallas del recurso tutor: listado con busqueda ({@code GET /}), detalle
 * ({@code GET /{id}}) y alta de perfil ({@code GET}/{@code POST /nuevo-tutor}).
 */
@Controller
public class TutorController {

    private static final String NEW_VIEW = "tutor-new";
    private static final String PUBLISH_FORM_ATTRIBUTE = "tutorPublishForm";

    private final TutorService tutorService;

    @Autowired
    public TutorController(final TutorService tutorService) {
        this.tutorService = tutorService;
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
        final Page<Tutor> tutors = tutorService.search(searchForm.toCriteria());

        return new ModelAndView("tutores").addObject("tutors", tutors);
    }

    @RequestMapping(value = "/{id:\\d+}", method = RequestMethod.GET)
    public ModelAndView detail(@PathVariable final long id) {
        final Tutor tutor = tutorService.getPublishedById(id);

        return new ModelAndView("tutor-detail").addObject("tutor", tutor);
    }

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.GET)
    public ModelAndView newTutor(@ModelAttribute(PUBLISH_FORM_ATTRIBUTE) final TutorPublishForm form) {
        // El tope de la foto lo define el validador: la vista lo muestra y el
        // JS avisa antes de subir, sin repetir el numero en tres lugares.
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
