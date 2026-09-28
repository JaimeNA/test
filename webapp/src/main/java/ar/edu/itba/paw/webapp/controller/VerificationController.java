package ar.edu.itba.paw.webapp.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Collection;

import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.LoginForm;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.services.VerificationTokenService;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Token;

@Controller
public class VerificationController {

    private static final Logger LOGGER = LoggerFactory.getLogger(VerificationController.class);

    private final UserService userService;
    private final VerificationTokenService verificationTokenService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;

    @Autowired
    public VerificationController(
        final UserService userService,
        final VerificationTokenService verificationTokenService,
        final SessionPrincipalRefresher sessionPrincipalRefresher) {

        this.userService = userService;
        this.verificationTokenService = verificationTokenService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
    }

    @RequestMapping(value = "/send-verification-email", method = RequestMethod.POST)
    public ModelAndView verificationEmail(@ModelAttribute("currentUser") final User currentUser) {

        ModelAndView mv = new ModelAndView("redirect:/send-verification-email");

        verificationTokenService.createVerificationTokenForUser(currentUser);

        mv.addObject("message", "verification.emailSent");

        return mv;
    }

    @RequestMapping(value = "/send-verification-email")
    public ModelAndView showVerificationEmailSent() {

        ModelAndView mv = new ModelAndView("verification-email-sent");

        return mv;
    }

    @RequestMapping(value = "/not-verified")
    public ModelAndView showNotVerified() {

        ModelAndView mv = new ModelAndView("account-not-verified");

        return mv;
    }

    @RequestMapping(value = "/verify-email")
    public ModelAndView verifyEmail(
        @RequestParam("token") final String token,
        RedirectAttributes redirectAttributes) {

        final User user = userService.verify(token);

        // Update the current session too if the user is logged in
        sessionPrincipalRefresher.refresh(user);

        ModelAndView mv = new ModelAndView("redirect:/verification-status");
        mv.addObject("verificationSuccessful", true);
        
        return mv;
    }

    @RequestMapping(value = "/verification-status")
    public ModelAndView verificationStatus() {
        return new ModelAndView("verification-status");
    }
}