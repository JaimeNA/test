package ar.edu.itba.paw.webapp.i18n;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import javax.servlet.http.Cookie;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.i18n.TimeZoneAwareLocaleContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Where a request's clock comes from: the profile of whoever is logged in,
 * else what the browser said through the cookie, else the default.
 */
class UserLocaleContextResolverTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");

    private final UserLocaleContextResolver resolver = new UserLocaleContextResolver();

    @BeforeEach
    void configureDefaults() {
        resolver.setDefaultLocale(Locale.of("es"));
        resolver.setDefaultTimeZone(TimeZone.getTimeZone(User.DEFAULT_TIMEZONE));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticateAs(final ZoneId timezone) {
        final User user = new User(1L, "ana@mail.com", "hash", "Ana", null, "es", timezone, OffsetDateTime.now());
        final PawUserDetails principal = new PawUserDetails(user, List.of("ROLE_STUDENT"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private ZoneId resolvedZone(final MockHttpServletRequest request) {
        return ((TimeZoneAwareLocaleContext) resolver.resolveLocaleContext(request)).getTimeZone().toZoneId();
    }

    @Test
    void aVisitorWithNoCookieGetsTheDefaultZone() {
        assertEquals(User.DEFAULT_TIMEZONE, resolvedZone(new MockHttpServletRequest()));
    }

    @Test
    void aVisitorGetsTheZoneTheirBrowserReported() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(UserLocaleContextResolver.TIMEZONE_COOKIE, "Europe/Madrid"));

        assertEquals(MADRID, resolvedZone(request));
    }

    @ValueSource(strings = {"Mars/Olympus_Mons", "+03:00", "Etc/GMT+3", "", "<script>"})
    @ParameterizedTest
    void aCookieThatNamesNoRegionFallsBackToTheDefault(final String value) {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(UserLocaleContextResolver.TIMEZONE_COOKIE, value));

        assertEquals(User.DEFAULT_TIMEZONE, resolvedZone(request));
    }

    @Test
    void theProfileOfTheAuthenticatedUserWinsOverTheCookie() {
        authenticateAs(TOKYO);
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(UserLocaleContextResolver.TIMEZONE_COOKIE, "Europe/Madrid"));

        assertEquals(TOKYO, resolvedZone(request));
    }

    @Test
    void theLocaleStaysTheDefaultWhateverTheBrowserAsksFor() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addPreferredLocale(Locale.ENGLISH);

        assertEquals(Locale.of("es"), resolver.resolveLocale(request));
    }

    @Test
    void theContextCannotBeSetPerRequest() {
        assertThrows(UnsupportedOperationException.class, () -> resolver.setLocale(
                new MockHttpServletRequest(), new MockHttpServletResponse(), Locale.ENGLISH));
    }
}
