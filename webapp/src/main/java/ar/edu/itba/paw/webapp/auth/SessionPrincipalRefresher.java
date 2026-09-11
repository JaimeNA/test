package ar.edu.itba.paw.webapp.auth;

import java.util.List;
import java.util.stream.Collectors;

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

    public void refresh(final User updatedUser, final List<String> roles) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        final PawUserDetails newPrincipal = new PawUserDetails(updatedUser, roles);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                newPrincipal, authentication.getCredentials(), newPrincipal.getAuthorities()));
    }

    /** Same user data, unchanged roles: keeps whatever authorities the session already had. */
    public void refresh(final User updatedUser) {
        final PawUserDetails oldPrincipal = (PawUserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        refresh(updatedUser, oldPrincipal.getAuthorities().stream()
                .map(Object::toString).collect(Collectors.toList()));
    }
}
