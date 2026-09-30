package ar.edu.itba.paw.webapp.controller;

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
import ar.edu.itba.paw.webapp.form.LoginForm;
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
        final BindingResult errors
    ) {
        if (errors.hasErrors()) {
            return forgotPassword(form);
        }
        passwordTokenService.createPasswordResetTokenForUser(form.getEmail());

        ModelAndView mv = new ModelAndView("login");
        mv.addObject("loginForm", new LoginForm());
        mv.addObject("message", "forgotPassword.emailSent");

        return mv;
    }

    // @RequestMapping(value = "/changePassword", method = RequestMethod.POST)
    // public ModelAndView changePassword(
    //     @AuthenticationPrincipal PawAuthUser authUser,
    //     @Valid @ModelAttribute UpdatePasswordForm form,
    //     final BindingResult errors,
    //     RedirectAttributes redirectAttributes
    //     ) {

    //     // Return to the same page if an error occurs
    //     if (errors.hasErrors()) {
    //         ModelAndView mv = new ModelAndView("update-password");
    //         mv.addObject("updatePasswordForm", form);
    //         return mv;
    //     }

    //     if (!passwordTokenService.isValidPasswordResetToken(form.getToken())) {
    //         ModelAndView mv = new ModelAndView("redirect:/login");
    //         return mv;
    //     }

    //     final Optional<Token> passTokenOpt = passwordTokenService.findByToken(form.getToken());

    //     // We already know it exists
    //     final Token passToken = passTokenOpt.get();

    //     userService.updatePassword(passToken.getUserId(), form.getNewPassword());

    //     // Reset the form on success
    //     form = new UpdatePasswordForm(); 
        
    //     if (authUser == null) {
    //         // If no user, go to login
    //         ModelAndView mv = new ModelAndView("redirect:/login");
    //         redirectAttributes.addFlashAttribute("message", "UpdatedPassword.authForm.password");
    //         return mv;
    //     }
        
    //     ModelAndView mv = new ModelAndView("redirect:/");
    //     redirectAttributes.addFlashAttribute("message", "UpdatedPassword.authForm.password");

    //     return mv;
    // }

    // @RequestMapping(value = "/changePassword")
    // public ModelAndView showChangePasswordPage(
    //     @ModelAttribute UpdatePasswordForm form) {

    //     ModelAndView mv = new ModelAndView();

    //     if(!passwordTokenService.isValidPasswordResetToken(form.getToken())) {
            
    //         mv.setViewName("redirect:/login");
    //         return mv;
    //     }

    //     mv.setViewName("update-password");
    //     mv.addObject("updatePasswordForm", form);

    //     return mv;
    // }
}