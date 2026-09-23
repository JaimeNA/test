package ar.edu.itba.paw.webapp.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;

/**
 * Sole place that reads the authenticated principal into a domain object:
 * no controller casts authentication.getPrincipal() on its own.
 */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute("currentUser")
    public User currentUser(@AuthenticationPrincipal final PawUserDetails principal) {
        return principal == null ? null : principal.getUser();
    }
}
