package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.ZoneId;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

import ar.edu.itba.paw.services.UserService;

import ar.edu.itba.paw.webapp.form.RegisterForm;
import ar.edu.itba.paw.webapp.form.LoginForm;
import ar.edu.itba.paw.model.User;

@Controller
public class UserController {
 
    private static final Logger LOGGER = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;
 
    @Autowired
    public UserController(final UserService userService) {
        this.userService = userService;
    }
 
    @RequestMapping(value = "/login")
    public ModelAndView login() {
        ModelAndView mv = new ModelAndView("login");
        mv.addObject("loginForm", new LoginForm());
        return mv;
    }

    @RequestMapping(value = "/register")
    public ModelAndView register(@ModelAttribute RegisterForm form) {
        ModelAndView mv = new ModelAndView("register");
        mv.addObject("registerForm", form);
        return mv;
    }

    /**
     * The new account starts in the zone the visitor was browsing in (the one
     * their browser reported, resolved by the locale resolver), so the site
     * keeps showing them the clock they already saw.
     */
    @RequestMapping(value = "/register", method = RequestMethod.POST)
    public ModelAndView createUser(
            @Valid @ModelAttribute RegisterForm form,
            final BindingResult errors,
            final ZoneId viewerZone) {

        if (errors.hasErrors()) {
            return new ModelAndView("register");
        }

        LOGGER.debug("About to attempt register email {}", form.getEmail());

        // TODO: Get locale from browser
        final User user = userService.create(
                    form.getEmail(),
                    form.getName(),
                    form.getPassword(),
                    "es",
                    viewerZone);

        return new ModelAndView("redirect:/login");
    }
}
 
