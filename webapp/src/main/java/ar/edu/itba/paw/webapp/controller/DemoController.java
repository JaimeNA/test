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
import ar.edu.itba.paw.webapp.form.ReservationForm;

@Controller
public class DemoController {

    private final TutorService tutorService;

    @Autowired
    public DemoController(final TutorService tutorService) {
        this.tutorService = tutorService;
    }

    @RequestMapping(value = "/components", method = RequestMethod.GET)
    public ModelAndView componentes() {
        final ModelAndView mav = new ModelAndView("components");
        mav.addObject("tutors", tutorService.findAll());
        mav.addObject("reservationForm", new ReservationForm());
        return mav;
    }

    @RequestMapping(value = "/components/reservation", method = RequestMethod.POST)
    public ModelAndView reservation(@Valid @ModelAttribute("reservationForm") final ReservationForm reservationForm,
                                  final BindingResult result,
                                  final RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            final ModelAndView mav = new ModelAndView("components");
            mav.addObject("tutors", tutorService.findAll());
            mav.addObject("reservationForm", reservationForm);
            return mav;
        }
        redirectAttributes.addFlashAttribute("reserved", true);
        redirectAttributes.addFlashAttribute("reservationName", reservationForm.getName());
        return new ModelAndView("redirect:/components");
    }
}
