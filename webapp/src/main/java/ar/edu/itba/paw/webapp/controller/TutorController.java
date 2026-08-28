package ar.edu.itba.paw.webapp.controller;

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

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.form.TutorPublishForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;
import ar.edu.itba.paw.webapp.viewmodel.DemoTutorData;
import ar.edu.itba.paw.webapp.viewmodel.TutorCardView;

/**
 * Pantallas del recurso tutor: listado ({@code GET /}), detalle
 * ({@code GET /{id}}) y alta de perfil ({@code GET}/{@code POST /nuevo-tutor}).
 *
 * El listado y el detalle todavía no pasan por {@code TutorService}/persistencia:
 * usan {@link DemoTutorData}. En el detalle, si el id no está en el seed puede
 * ser un perfil publicado en la sesión del browser (vive en sessionStorage): se
 * sirve igual la vista con {@code tutor} nulo y el JS lo resuelve; si tampoco
 * está ahí, la vista muestra "tutor no encontrado".
 */
@Controller
public class TutorController {

    private static final String NEW_VIEW = "tutor-new";
    private static final String FORM_ATTRIBUTE = "tutorPublishForm";

    private final TutorService tutorService;

    @Autowired
    public TutorController(final TutorService tutorService) {
        this.tutorService = tutorService;
    }

    @RequestMapping("/")
    public ModelAndView tutorList() {
        final List<TutorCardView> tutors = DemoTutorData.seed();

        final ModelAndView mav = new ModelAndView("tutores");
        mav.addObject("tutors", tutors);
        mav.addObject("tutorsJson", DemoTutorData.seedJson(tutors));
        mav.addObject("emptyTutor", DemoTutorData.blank());
        return mav;
    }

    @RequestMapping(value = "/{id:\\d+}", method = RequestMethod.GET)
    public ModelAndView detail(@PathVariable final long id) {
        final List<TutorCardView> seed = DemoTutorData.seed();
        TutorCardView tutor = null;
        for (final TutorCardView t : seed) {
            if (t.getId() == id) {
                tutor = t;
                break;
            }
        }

        final ModelAndView mav = new ModelAndView("tutor-detail");
        mav.addObject("tutorId", id);
        mav.addObject("tutor", tutor);
        mav.addObject("tutorsJson", DemoTutorData.seedJson(seed));
        mav.addObject("emptyTutor", DemoTutorData.blank());
        return mav;
    }

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.GET)
    public ModelAndView newTutor(@ModelAttribute(FORM_ATTRIBUTE) final TutorPublishForm form) {
        // El tope de la foto lo define el validador: la vista lo muestra y el
        // JS avisa antes de subir, sin repetir el numero en tres lugares.
        return new ModelAndView(NEW_VIEW).addObject("maxPhotoBytes", ProfilePhotoValidator.MAX_BYTES);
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
