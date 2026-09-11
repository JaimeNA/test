package ar.edu.itba.paw.webapp.controller;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;
import ar.edu.itba.paw.webapp.form.ChangePasswordForm;
import ar.edu.itba.paw.webapp.form.EditProfileForm;

/**
 * Cuenta del usuario autenticado. Nunca recibe un id por URL: el user editado
 * es siempre el principal, resuelto por {@link CurrentUserAdvice}.
 */
@Controller
@RequestMapping("/profile")
public class ProfileController {

    private static final String VIEW = "profile";
    private static final String EDIT_FORM_ATTRIBUTE = "editProfileForm";

    private final UserService userService;

    @Autowired
    public ProfileController(final UserService userService) {
        this.userService = userService;
    }

    @ModelAttribute(EDIT_FORM_ATTRIBUTE)
    public EditProfileForm editProfileForm(@ModelAttribute("currentUser") final User currentUser) {
        return EditProfileForm.of(currentUser);
    }

    @RequestMapping(method = RequestMethod.GET)
    public ModelAndView profile() {
        return new ModelAndView(VIEW);
    }

    @PostMapping
    public ModelAndView updateProfile(
            @Valid @ModelAttribute(EDIT_FORM_ATTRIBUTE) final EditProfileForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            return new ModelAndView(VIEW);
        }

        userService.updateProfile(currentUser.getUserId(), form.getName(), form.getDescription(),
                form.getLocale(), form.getTimezone());

        // The session's Authentication still carries the pre-edit User until
        // re-login: without this, the next request's currentUser (resolved
        // from the session principal, not re-read from the DB) would show
        // stale name/description even though the row already changed.
        refreshSessionPrincipal(new User(currentUser.getUserId(), currentUser.getEmail(), currentUser.getPassword(),
                form.getName(), form.getDescription(), form.getLocale(), form.getTimezone(),
                currentUser.getCreatedAt()));

        return new ModelAndView("redirect:/profile");
    }

    @PostMapping("/password")
    public ModelAndView changePassword(
            @Valid @ModelAttribute("changePasswordForm") final ChangePasswordForm form,
            final BindingResult errors,
            @ModelAttribute("currentUser") final User currentUser
    ) {
        if (errors.hasErrors()) {
            return new ModelAndView(VIEW);
        }

        userService.changePassword(currentUser.getUserId(), form.getCurrentPassword(), form.getNewPassword());

        return new ModelAndView("redirect:/profile");
    }

    private void refreshSessionPrincipal(final User updatedUser) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        final PawUserDetails oldPrincipal = (PawUserDetails) authentication.getPrincipal();
        final PawUserDetails newPrincipal = new PawUserDetails(updatedUser, oldPrincipal.getAuthorities().stream()
                .map(Object::toString).collect(java.util.stream.Collectors.toList()));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                newPrincipal, authentication.getCredentials(), newPrincipal.getAuthorities()));
    }
}
