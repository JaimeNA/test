package ar.edu.itba.paw.webapp.controller;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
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
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CurrentUserAdvice {

    @ModelAttribute("currentUser")
    public User currentUser(@AuthenticationPrincipal final PawUserDetails principal) {
        return principal == null ? null : principal.getUser();
    }
}
