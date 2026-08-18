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

import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.form.ReservaForm;

@Controller
public class DemoController {

    private final TutorService tutorService;

    @Autowired
    public DemoController(final TutorService tutorService) {
        this.tutorService = tutorService;
    }

    @RequestMapping(value = "/componentes", method = RequestMethod.GET)
    public ModelAndView componentes() {
        final ModelAndView mav = new ModelAndView("componentes");
        mav.addObject("tutores", tutorService.findAll());
        mav.addObject("reservaForm", new ReservaForm());
        return mav;
    }

    @RequestMapping(value = "/componentes/reservar", method = RequestMethod.POST)
    public ModelAndView reservar(@Valid @ModelAttribute("reservaForm") final ReservaForm reservaForm,
                                  final BindingResult result,
                                  final RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            final ModelAndView mav = new ModelAndView("componentes");
            mav.addObject("tutores", tutorService.findAll());
            mav.addObject("reservaForm", reservaForm);
            return mav;
        }
        redirectAttributes.addFlashAttribute("reservado", true);
        redirectAttributes.addFlashAttribute("reservaNombre", reservaForm.getNombre());
        return new ModelAndView("redirect:/componentes");
    }
}
