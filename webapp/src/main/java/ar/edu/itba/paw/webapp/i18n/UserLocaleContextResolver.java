package ar.edu.itba.paw.webapp.i18n;

import java.util.Locale;
import java.util.TimeZone;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.SimpleTimeZoneAwareLocaleContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.i18n.AbstractLocaleContextResolver;
import org.springframework.web.util.WebUtils;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;

/**
 * Where the locale and the time zone of a request come from.
 *
 * <p>HTTP negotiates a language ({@code Accept-Language}) but says nothing
 * about the clock the reader lives by, so the zone is resolved in this order:
 * the one saved on the profile of the authenticated user; else the one the
 * browser reported through the {@value #TIMEZONE_COOKIE} cookie, when it names
 * a real region; else the default. Once resolved, Spring hands it to
 * controllers as a {@code ZoneId} argument, to {@code LocaleContextHolder}
 * and to the JSTL formatting tags: nothing else in the web layer needs to
 * know where it came from.</p>
 *
 * <p>The locale is pinned to the default for now: the English bundle is not
 * complete yet, and negotiating it rendered pages half in each language.</p>
 */
public class UserLocaleContextResolver extends AbstractLocaleContextResolver {

    /** Cookie the page scripts write the browser's zone into, for visitors with no profile to read it from. */
    public static final String TIMEZONE_COOKIE = "parlaTimezone";

    @Override
    public LocaleContext resolveLocaleContext(final HttpServletRequest request) {
        final Locale locale = getDefaultLocale() != null ? getDefaultLocale() : request.getLocale();
        return new SimpleTimeZoneAwareLocaleContext(locale, timeZoneOf(request, currentUser()));
    }

    @Override
    public void setLocaleContext(final HttpServletRequest request, final HttpServletResponse response,
                                 final LocaleContext localeContext) {
        throw new UnsupportedOperationException(
                "The locale and the time zone come from the user's profile or the browser; they are not set per request");
    }

    private TimeZone timeZoneOf(final HttpServletRequest request, final User user) {
        if (user != null) {
            return TimeZone.getTimeZone(user.getTimezone());
        }
        final Cookie cookie = WebUtils.getCookie(request, TIMEZONE_COOKIE);
        if (cookie != null) {
            return TimeZones.regionOf(cookie.getValue())
                    .map(TimeZone::getTimeZone)
                    .orElseGet(this::defaultTimeZone);
        }
        return defaultTimeZone();
    }

    private TimeZone defaultTimeZone() {
        return getDefaultTimeZone() != null ? getDefaultTimeZone() : TimeZone.getTimeZone(User.DEFAULT_TIMEZONE);
    }

    private static User currentUser() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof PawUserDetails)) {
            return null;
        }
        return ((PawUserDetails) authentication.getPrincipal()).getUser();
    }
}
