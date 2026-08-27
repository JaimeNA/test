package ar.edu.itba.paw.webapp.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.webapp.viewmodel.DemoTutorData;
import ar.edu.itba.paw.webapp.viewmodel.TutorCardView;

/**
 * Pantalla de un tutor: {@code GET /{id}}. Muestra descripción, foto, idiomas
 * con niveles, precio, modalidad, dirección (si es presencial) y el calendario
 * semanal para reservar.
 *
 * Igual que {@link TutorListController}, todavía no pasa por
 * {@code TutorService}/persistencia — usa {@link DemoTutorData}. Si el id no
 * está en el seed puede ser un perfil publicado en la sesión del browser
 * (vive en sessionStorage): se sirve igual la vista con {@code tutor} nulo y el
 * JS lo resuelve; si tampoco está ahí, la vista muestra "tutor no encontrado".
 */
@Controller
public class TutorDetailController {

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
}
