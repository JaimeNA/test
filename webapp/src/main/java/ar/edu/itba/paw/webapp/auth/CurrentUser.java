package ar.edu.itba.paw.webapp.auth;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.UserService;

/**
 * The user who sent the request: the one place of the web that reads the
 * principal, so no resource casts {@code getPrincipal()} on its own.
 * A visitor (no credential) is an empty result, never an error: whether a
 * request needs a signed-in user is decided by the security rules.
 */
@Component
public class CurrentUser {

    private final UserService userService;

    @Autowired
    public CurrentUser(final UserService userService) {
        this.userService = userService;
    }

    /** Id of the signed-in user; empty for a visitor. It reads the token only, not the database. */
    public Optional<Long> id() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof PawUserDetails)) {
            return Optional.empty();
        }
        return Optional.of(((PawUserDetails) authentication.getPrincipal()).getId());
    }

    /** The signed-in user as stored now (roles included); empty for a visitor. */
    public Optional<User> get() {
        return id().flatMap(userService::findById);
    }
}
