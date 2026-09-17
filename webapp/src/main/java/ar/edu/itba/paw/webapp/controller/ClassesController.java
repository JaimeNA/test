package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.User;

/**
 * Every class the authenticated user takes part in, on both sides of a
 * booking. One screen for both because a user can be a student and a tutor at
 * the same time, and each half used to live on a different page.
 *
 * <p>Both sides are always loaded: which tabs a user actually gets is decided
 * by the security taglib in the view, never by a role check here (CLAUDE.md).
 * For someone who never published a tutor profile the tutor side is simply
 * empty.</p>
 */
@Controller
@RequestMapping("/classes")
public class ClassesController {

    private static final String VIEW = "classes";

    private final MyClassesView myClassesView;

    @Autowired
    public ClassesController(final MyClassesView myClassesView) {
        this.myClassesView = myClassesView;
    }

    @RequestMapping(method = RequestMethod.GET)
    public ModelAndView classes(
            @RequestParam(name = "tab", defaultValue = "STUDENT") final ClassesTab tab,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        return new ModelAndView(VIEW)
                .addObject("tab", tab)
                .addObject("studentClasses", myClassesView.forStudent(currentUser.getUserId()))
                .addObject("tutorClasses", myClassesView.forTutor(currentUser.getUserId()));
    }
}
