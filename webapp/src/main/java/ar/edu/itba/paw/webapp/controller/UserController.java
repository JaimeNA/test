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
import ar.edu.itba.paw.model.User;

@Controller
public class UserController {

    private final UserService userService;

    @Autowired
    public UserController(final UserService userService) {
        this.userService = userService;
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

        logInAfterRegistration(user, request);

        return new ModelAndView("redirect:/");
    }

    /**
     * Registering counts as logging in: build the session Authentication
     * ourselves instead of bouncing the new user to /login. The session id is
     * rotated first so a session fixed before registration (e.g. planted by
     * an attacker via a shared link) can't ride along as an authenticated one.
     */
    private void logInAfterRegistration(final User user, final HttpServletRequest request) {
        request.getSession();
        request.changeSessionId();

        final PawUserDetails userDetails = new PawUserDetails(user);
        final UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails,
                null, userDetails.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetails(request));

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
