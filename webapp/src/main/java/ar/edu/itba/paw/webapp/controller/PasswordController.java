package ar.edu.itba.paw.webapp.controller;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.services.PasswordTokenService;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.ResetPasswordForm;
import ar.edu.itba.paw.webapp.form.ForgotPasswordForm;

@Controller
public class PasswordController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordController.class);

    private final UserService userService;
    private final PasswordTokenService passwordTokenService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;

    @Autowired
    public PasswordController(
        final UserService userService,
        final PasswordTokenService passwordTokenService,
        final SessionPrincipalRefresher sessionPrincipalRefresher) {

        this.userService = userService;
        this.passwordTokenService = passwordTokenService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
    }


    @RequestMapping(value = "/forgot-password")
    public ModelAndView forgotPassword(
        @ModelAttribute("forgotPasswordForm") final ForgotPasswordForm form
        ) {

        ModelAndView mv = new ModelAndView("forgot-password");

        return mv;
    }

    @RequestMapping(value = "/forgot-password", method = RequestMethod.POST)
    public ModelAndView forgotPassword(
        @Valid @ModelAttribute ForgotPasswordForm form,
        final BindingResult errors,
        final RedirectAttributes redirectAttributes
    ) {
        if (errors.hasErrors()) {
            return forgotPassword(form);
        }
        passwordTokenService.createPasswordResetTokenForUser(form.getEmail());

        redirectAttributes.addFlashAttribute("message", "forgotPassword.emailSent");
        return new ModelAndView("redirect:/login");
    }

    @RequestMapping(value = "/reset-password", method = RequestMethod.POST)
    public ModelAndView resetPassword(
        @Valid @ModelAttribute ResetPasswordForm form,
        final BindingResult errors,
        final HttpServletRequest request
        ) {

        // Return to the same page if an error occurs
        if (errors.hasErrors()) {
            ModelAndView mv = new ModelAndView("reset-password");
            mv.addObject("resetPasswordForm", form);
            return mv;
        }

        User user = userService.changePasswordBytToken(form.getToken(), form.getNewPassword());

        // Log in the user
        sessionPrincipalRefresher.refresh(user, request);

        ModelAndView mv = new ModelAndView("redirect:/");
        return mv;
    }

    @RequestMapping(value = "/reset-password")
    public ModelAndView resetPasswordPage(
        @ModelAttribute ResetPasswordForm form) {

        ModelAndView mv = new ModelAndView();

        if(!passwordTokenService.isValidPasswordResetToken(form.getToken())) {
            mv.setViewName("redirect:/login");
            return mv;
        }

        mv.setViewName("reset-password");
        mv.addObject("resetPasswordForm", form);

        return mv;
    }
}