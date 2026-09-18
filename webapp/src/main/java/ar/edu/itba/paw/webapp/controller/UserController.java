package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.time.ZoneId;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

import ar.edu.itba.paw.services.UserService;

import ar.edu.itba.paw.webapp.form.RegisterForm;
import ar.edu.itba.paw.webapp.form.LoginForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;
import ar.edu.itba.paw.model.User;

@Controller
public class UserController {

    private final UserService userService;
    private final UserDetailsService userDetailsService;

    @Autowired
    public UserController(final UserService userService, final UserDetailsService userDetailsService) {
        this.userService = userService;
        this.userDetailsService = userDetailsService;
    }

    /** Exposes the photo upload limit to every view this controller renders (register). */
    @ModelAttribute("maxPhotoBytes")
    public long maxPhotoBytes() {
        return ProfilePhotoValidator.MAX_BYTES;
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
            final ZoneId viewerZone,
            final HttpServletRequest request) {

        if (errors.hasErrors()) {
            return new ModelAndView("register");
        }

        // TODO: Get locale from browser
        final User user = userService.create(
                form.getEmail(),
                form.getName(),
                form.getPassword(),
                "es",
                viewerZone);

        final byte[] photoBytes = form.getProfilePhotoBytes();
        if (photoBytes != null) {
            userService.updateProfilePhoto(user.getUserId(), photoBytes);
        }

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

        final UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        final UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails,
                null, userDetails.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetails(request));

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
