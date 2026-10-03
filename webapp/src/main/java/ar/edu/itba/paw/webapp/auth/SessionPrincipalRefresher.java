package ar.edu.itba.paw.webapp.auth;

import javax.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.User;

/**
 * The session's Authentication is built once at login and never re-read from
 * the DB after that: any controller that changes the current user's own row
 * (name, photo, roles) must swap the principal itself, or the rest of the
 * request/session keeps showing the pre-edit User — e.g. the navbar still
 * offering "Publicar mi perfil de tutor" to a user who just became one,
 * because {@code hasRole('ROLE_TUTOR')} reads the stale authorities.
 */
@Component
public class SessionPrincipalRefresher {

    /** {@code updatedUser} carries its own roles, so the new authorities come from it directly. */
    public void refresh(final User updatedUser) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        final PawUserDetails newPrincipal = new PawUserDetails(updatedUser);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                newPrincipal, authentication.getCredentials(), newPrincipal.getAuthorities()));
    }

    public void refresh(final User user, final HttpServletRequest request) {
        // Rotate the id if a session already exists (pre-login or someone else's), never create one here.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }

        final PawUserDetails principal = new PawUserDetails(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
