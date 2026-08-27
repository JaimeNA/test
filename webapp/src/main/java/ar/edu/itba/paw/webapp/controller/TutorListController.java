package ar.edu.itba.paw.webapp.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.webapp.viewmodel.DemoTutorData;
import ar.edu.itba.paw.webapp.viewmodel.TutorCardView;

/**
 * Página principal del MVP: listado de tutores con filtros, reserva de
 * turno y alta de perfil. Datos hardcodeados en memoria (ver
 * {@link DemoTutorData}) — es la maqueta funcional del diseño, todavía sin
 * cablear a {@code TutorService}/persistencia real.
 */
@Controller
public class TutorListController {

    @RequestMapping("/")
    public ModelAndView tutorList() {
        List<TutorCardView> tutors = DemoTutorData.seed();

        ModelAndView mav = new ModelAndView("tutores");
        mav.addObject("tutors", tutors);
        mav.addObject("tutorsJson", DemoTutorData.seedJson(tutors));
        mav.addObject("emptyTutor", DemoTutorData.blank());
        return mav;
    }
}
