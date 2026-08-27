package ar.edu.itba.paw.webapp.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;

/**
 * Pantalla completa para publicar un perfil de tutor: {@code GET /nuevo-tutor}
 * (reemplaza al modal del listado). El alta en sí la hace el JS —guarda el
 * perfil en sessionStorage y redirige a {@code /{id}}— porque todavía no hay
 * persistencia real (ver {@link TutorListController}).
 */
@Controller
public class NewTutorController {

    @RequestMapping(value = "/nuevo-tutor", method = RequestMethod.GET)
    public ModelAndView newTutor() {
        return new ModelAndView("tutor-new");
    }
}
