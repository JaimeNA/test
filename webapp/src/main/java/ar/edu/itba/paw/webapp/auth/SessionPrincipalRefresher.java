package ar.edu.itba.paw.webapp.auth;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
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

    private static final String REMEMBER_ME_COOKIE = "remember-me";

    /** {@code updatedUser} carries its own roles, so the new authorities come from it directly. */
    public void refresh(final User updatedUser) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        final PawUserDetails newPrincipal = new PawUserDetails(updatedUser);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                newPrincipal, authentication.getCredentials(), newPrincipal.getAuthorities()));
    }

    public void signIn(final User user, final HttpServletRequest request) {
        // Rotate the id if a session already exists (pre-login or someone else's), never create one here.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }

        final PawUserDetails principal = new PawUserDetails(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    /**
     * Drops the current user's authentication and remember-me cookie but keeps the HTTP
     * session alive. Invalidating it would leave the browser holding a stale JSESSIONID,
     * and {@code invalidSessionUrl("/login")} would then hijack the next redirect.
     */
    public void signOut(final HttpServletRequest request, final HttpServletResponse response) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        final SecurityContextLogoutHandler contextHandler = new SecurityContextLogoutHandler();
        contextHandler.setInvalidateHttpSession(false);
        contextHandler.logout(request, response, authentication);

        // Without this, RememberMeAuthenticationFilter logs the user straight back in.
        new CookieClearingLogoutHandler(REMEMBER_ME_COOKIE).logout(request, response, authentication);
    }
}
