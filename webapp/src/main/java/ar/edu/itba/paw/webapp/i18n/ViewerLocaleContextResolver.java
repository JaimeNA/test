package ar.edu.itba.paw.webapp.i18n;

import java.time.ZoneId;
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
 * Locale and time zone of every request. The language is negotiated with the
 * browser's {@code Accept-Language}, as the inherited resolver does. HTTP says
 * nothing about the clock the reader lives by, so the zone is the one saved on
 * the profile, or for a visitor the one their browser reported in the
 * {@value #TIMEZONE_COOKIE} cookie (see timezone.js), or the default.
 *
 * Spring hands the zone to controllers as a {@code ZoneId} argument and to
 * the JSTL formatting tags: nothing else in the web layer resolves it.
 */
public class ViewerLocaleContextResolver extends AcceptHeaderLocaleResolver implements LocaleContextResolver {

    /** Cookie timezone.js writes the browser's zone into. */
    public static final String TIMEZONE_COOKIE = "parlaTimezone";

    @Override
    public LocaleContext resolveLocaleContext(final HttpServletRequest request) {
        return new SimpleTimeZoneAwareLocaleContext(resolveLocale(request), TimeZone.getTimeZone(zoneOf(request)));
    }

    @Override
    public void setLocaleContext(final HttpServletRequest request, final HttpServletResponse response,
                                 final LocaleContext localeContext) {
        throw new UnsupportedOperationException(
                "The time zone comes from the user's profile or the browser; it is not set per request");
    }

    /**
     * Runs inside the DispatcherServlet, after the Spring Security filter
     * chain, so the principal is already in place; it is read here and not
     * through {@code CurrentUserAdvice} because the zone is resolved before
     * any controller advice runs.
     */
    private static ZoneId zoneOf(final HttpServletRequest request) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof PawUserDetails) {
            return ((PawUserDetails) authentication.getPrincipal()).getUser().getTimezone();
        }
        final Cookie cookie = WebUtils.getCookie(request, TIMEZONE_COOKIE);
        return Optional.ofNullable(cookie)
                .flatMap(c -> TimeZones.regionOf(c.getValue()))
                .orElse(User.DEFAULT_TIMEZONE);
    }
}
