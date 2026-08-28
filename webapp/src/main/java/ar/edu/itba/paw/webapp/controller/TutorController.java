package ar.edu.itba.paw.webapp.controller;

import java.time.LocalDateTime;
import javax.validation.Valid;
import java.util.Collections;

import org.springframework.validation.BindingResult;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.beans.factory.annotation.Autowired;

import ar.edu.itba.paw.webapp.form.TutorRegisterForm;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.EmailService;

@Controller
public class TutorController {
    private final TutorService ts;
    private final EmailService es;

    @Autowired
    public TutorController(
        final TutorService ts,
        final EmailService es
        ) {
        this.ts = ts;
        this.es = es;
    }

    // TODO: Delete
    @RequestMapping("/mail-test")
    public ModelAndView mailTest(
        @ModelAttribute TutorRegisterForm tutorForm
            ) {

        es.sendTestEmail();
        return new ModelAndView("redirect:/");
    }
    // TODO: Ask for all the data for the tutor
    @RequestMapping("/tutor-register")
    public ModelAndView tutorRegister(
        @ModelAttribute TutorRegisterForm tutorForm
            ) {

        final ModelAndView mov = new ModelAndView("tutor-register"); 
        mov.addObject("tutorRegisterForm", tutorForm);
        return mov;
    }

    @RequestMapping(value = "/tutor-register", method = RequestMethod.POST)
    public ModelAndView createUser(
        @Valid @ModelAttribute TutorRegisterForm tutorForm,
        final BindingResult errors
        ) {

        ModelAndView mv = new ModelAndView("tutor-register");
        mv.addObject("tutorRegisterForm", tutorForm);

        if (errors.hasErrors()) {
            return tutorRegister(tutorForm);
        }
        
        // NO BUSINESS LOGIC ON CONTROLLERS!
        ts.createTutor(
            tutorForm.getHeadline(), 
            tutorForm.getPresentation(),
            true,
            (short)120,
            Collections.emptyList()
            );

        return new ModelAndView("redirect:/");
    }
}
