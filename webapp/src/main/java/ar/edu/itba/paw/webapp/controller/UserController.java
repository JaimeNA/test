package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.time.ZoneId;
import java.util.Locale;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

import ar.edu.itba.paw.services.UserService;

import ar.edu.itba.paw.webapp.auth.PawUserDetails;
import ar.edu.itba.paw.webapp.form.RegisterForm;
import ar.edu.itba.paw.webapp.form.LoginForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.model.User;

@Controller
public class UserController {

    private final UserService userService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;

    @Autowired
    public UserController(
        final UserService userService,
        final SessionPrincipalRefresher sessionPrincipalRefresher
    ) {
        this.userService = userService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
    }

    // Not a class-level @ModelAttribute: createUser's redirect would expose it
    // as a ?maxPhotoBytes= query param (see ProfileController).
    private static ModelAndView registerView() {
        return new ModelAndView("register")
                .addObject("maxPhotoBytes", ProfilePhotoValidator.MAX_BYTES);
    }

    @RequestMapping(value = "/login")
    public ModelAndView login() {
        ModelAndView mv = new ModelAndView("login");
        mv.addObject("loginForm", new LoginForm());
        return mv;
    }

    @RequestMapping(value = "/register")
    public ModelAndView register(@ModelAttribute RegisterForm form) {
        return registerView().addObject("registerForm", form);
    }

    /**
     * The new account starts in the language and the zone the visitor was
     * browsing in (the ones their browser reported, resolved by the locale
     * resolver), so the site keeps showing them what they already saw and
     * their mails go out in that same language. The resolver only yields
     * languages the site supports, so the language code is always valid.
     */
    @RequestMapping(value = "/register", method = RequestMethod.POST)
    public ModelAndView createUser(
            @Valid @ModelAttribute RegisterForm form,
            final BindingResult errors,
            final Locale viewerLocale,
            final ZoneId viewerZone,
            final HttpServletRequest request) {

        if (errors.hasErrors()) {
            return registerView();
        }

        final User user = userService.create(
                form.getEmail(),
                form.getName(),
                form.getPassword(),
                viewerLocale.getLanguage(),
                viewerZone,
                form.getProfilePhotoBytes());
        
        sessionPrincipalRefresher.refresh(user);

        return new ModelAndView("redirect:/");
    }

}
