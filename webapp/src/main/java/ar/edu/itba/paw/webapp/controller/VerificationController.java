package ar.edu.itba.paw.webapp.controller;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.services.VerificationTokenService;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;

@Controller
public class VerificationController {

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

    /**
     * Flash attribute, not a model attribute: on a redirect the model becomes
     * query params, which the page never reads (and a message code taken from
     * the URL would let anyone pick what the page says). The flag survives
     * exactly one redirect, so a refresh of the page does not repeat the notice.
     */
    @RequestMapping(value = "/send-verification-email", method = RequestMethod.POST)
    public ModelAndView verificationEmail(@ModelAttribute("currentUser") final User currentUser,
                                          final RedirectAttributes redirectAttributes) {

        verificationTokenService.createVerificationTokenForUser(currentUser);

        redirectAttributes.addFlashAttribute("verificationEmailSent", true);

        return new ModelAndView("redirect:/send-verification-email");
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
        HttpServletRequest request,
        HttpServletResponse response,
        RedirectAttributes redirectAttributes) {

        userService.verify(token);

        // Clear the logged-in user's context (also invalidates the session)
        sessionPrincipalRefresher.signOut(request, response);

        ModelAndView mv = new ModelAndView("redirect:/verification-status");
        mv.addObject("verificationSuccessful", true);
        
        return mv;
    }

    @RequestMapping(value = "/verification-status")
    public ModelAndView verificationStatus() {
        return new ModelAndView("verification-status");
    }
}
