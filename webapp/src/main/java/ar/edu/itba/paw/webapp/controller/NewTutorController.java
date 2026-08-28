package ar.edu.itba.paw.webapp.controller;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.webapp.form.TutorPublishForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;

/**
 * Alta de perfil de tutor: {@code GET /nuevo-tutor} muestra el form y
 * {@code POST /nuevo-tutor} lo publica.
 */
@Controller
public class NewTutorController {

    private static final String VIEW = "tutor-new";
    private static final String FORM_ATTRIBUTE = "tutorPublishForm";

    private final TutorService tutorService;

    @Autowired
    public NewTutorController(final TutorService tutorService) {
        this.tutorService = tutorService;
    }

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.GET)
    public ModelAndView newTutor(@ModelAttribute(FORM_ATTRIBUTE) final TutorPublishForm form) {
        // El tope de la foto lo define el validador: la vista lo muestra y el
        // JS avisa antes de subir, sin repetir el numero en tres lugares.
        return new ModelAndView(VIEW).addObject("maxPhotoBytes", ProfilePhotoValidator.MAX_BYTES);
    }

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.POST)
    public ModelAndView publish(
            @Valid @ModelAttribute(FORM_ATTRIBUTE) final TutorPublishForm form,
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
