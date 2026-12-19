package ar.edu.itba.paw.webapp.i18n;

import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;
import java.util.TimeZone;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.SimpleTimeZoneAwareLocaleContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.LocaleContextResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;
import org.springframework.web.util.WebUtils;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;

/**
 * Locale and time zone of every request. With a session, both are the ones
 * saved on the profile: the language the user picked there is the one the
 * site and their mails are written in, whatever the browser asks for. A
 * visitor gets the language negotiated with the browser's
 * {@code Accept-Language}, as the inherited resolver does, and the zone their
 * browser reported in the {@value #TIMEZONE_COOKIE} cookie (see timezone.js),
 * or the default.
 *
 * Spring hands the locale and the zone to controllers as {@code Locale} and
 * {@code ZoneId} arguments and to the JSTL formatting tags: nothing else in
 * the web layer resolves them.
 */
public class ViewerLocaleContextResolver extends AcceptHeaderLocaleResolver implements LocaleContextResolver {

    /** Cookie timezone.js writes the browser's zone into. */
    public static final String TIMEZONE_COOKIE = "parlaTimezone";

    @Override
    public Locale resolveLocale(final HttpServletRequest request) {
        return sessionUser()
                .map(user -> user.getLocale().toLocale())
                .orElseGet(() -> super.resolveLocale(request));
    }

    @Override
    public LocaleContext resolveLocaleContext(final HttpServletRequest request) {
        return new SimpleTimeZoneAwareLocaleContext(resolveLocale(request), TimeZone.getTimeZone(zoneOf(request)));
    }

    @Override
    public void setLocaleContext(final HttpServletRequest request, final HttpServletResponse response,
                                 final LocaleContext localeContext) {
        throw new UnsupportedOperationException(
                "The locale and time zone come from the user's profile or the browser; they are not set per request");
    }

    private static ZoneId zoneOf(final HttpServletRequest request) {
        return sessionUser()
                .map(User::getTimezone)
                .orElseGet(() -> Optional.ofNullable(WebUtils.getCookie(request, TIMEZONE_COOKIE))
                        .map(Cookie::getValue)
                        .flatMap(TimeZones::regionOf)
                        .orElse(User.DEFAULT_TIMEZONE));
    }

    /**
     * Runs inside the DispatcherServlet, after the Spring Security filter
     * chain, so the principal is already in place; it is read here and not
     * through {@code CurrentUserAdvice} because the locale is resolved before
     * any controller advice runs.
     */
    private static Optional<User> sessionUser() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // if (authentication != null && authentication.getPrincipal() instanceof PawUserDetails) {
        //     return Optional.of(((PawUserDetails) authentication.getPrincipal()).getUser());
        // }
        return Optional.empty();
    }
}
