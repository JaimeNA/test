package ar.edu.itba.paw.webapp.i18n;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.TimeZone;
import java.util.stream.Stream;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.SimpleTimeZoneAwareLocaleContext;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.i18n.AbstractLocaleContextResolver;
import org.springframework.web.util.WebUtils;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;

/**
 * Where the locale and the time zone of a request come from. Both follow the
 * same rule: what the authenticated user saved on their profile wins; a
 * visitor gets what their browser reports; the default covers the rest.
 *
 * <p>Locale: the language saved on the account (picked by hand on
 * {@code /profile}, first set at sign-up from the browser). For a visitor,
 * it is negotiated over HTTP: the first language of the browser's
 * {@code Accept-Language} (in its own order of preference) that the site
 * supports, see {@link AppLocale}; a browser that sends no header, or only
 * languages the site does not have, gets the default. The browser's locale is
 * kept whole (e.g. {@code es-AR}, {@code en-GB}) whenever its language is the
 * one in use, so numbers and dates follow its region, while the bundle is
 * picked by the language alone.</p>
 *
 * <p>Time zone: HTTP says nothing about the clock the reader lives by, so a
 * visitor's comes from the {@value #TIMEZONE_COOKIE} cookie, when it names a
 * real region. Once resolved, Spring hands both to controllers as
 * {@code Locale}/{@code ZoneId} arguments, to {@code LocaleContextHolder} and
 * to the JSTL formatting tags: nothing else in the web layer needs to know
 * where they came from.</p>
 */
public class UserLocaleContextResolver extends AbstractLocaleContextResolver {

    /** Cookie the page scripts write the browser's zone into, for visitors with no profile to read it from. */
    public static final String TIMEZONE_COOKIE = "parlaTimezone";

    @Override
    public LocaleContext resolveLocaleContext(final HttpServletRequest request) {
        final User user = currentUser();
        return new SimpleTimeZoneAwareLocaleContext(localeOf(request, user), timeZoneOf(request, user));
    }

    @Override
    public void setLocaleContext(final HttpServletRequest request, final HttpServletResponse response,
                                 final LocaleContext localeContext) {
        throw new UnsupportedOperationException(
                "The locale and the time zone come from the user's profile or the browser; they are not set per request");
    }

    private Locale localeOf(final HttpServletRequest request, final User user) {
        if (user != null) {
            final String language = user.getLocale();
            return browserLocales(request)
                    .filter(locale -> locale.getLanguage().equals(language))
                    .findFirst()
                    .orElseGet(() -> Locale.of(language));
        }
        return browserLocales(request)
                .filter(UserLocaleContextResolver::isSupported)
                .findFirst()
                .orElseGet(this::defaultLocale);
    }

    /**
     * Without an {@code Accept-Language} header the container answers
     * {@code getLocales()} with the server's own locale, which says nothing
     * about the reader: that case counts as the browser asking for nothing.
     */
    private static Stream<Locale> browserLocales(final HttpServletRequest request) {
        if (request.getHeader(HttpHeaders.ACCEPT_LANGUAGE) == null) {
            return Stream.empty();
        }
        return Collections.list(request.getLocales()).stream();
    }

    private static boolean isSupported(final Locale locale) {
        return Arrays.stream(AppLocale.values())
                .anyMatch(supported -> supported.getCode().equals(locale.getLanguage()));
    }

    private Locale defaultLocale() {
        return getDefaultLocale() != null ? getDefaultLocale() : Locale.of(AppLocale.ES.getCode());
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
