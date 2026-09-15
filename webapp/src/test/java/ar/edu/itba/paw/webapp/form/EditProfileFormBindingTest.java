package ar.edu.itba.paw.webapp.form;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.validation.DataBinder;
import org.springframework.validation.FieldError;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The time zone reaches the form as the request parameter Spring binds to a
 * {@code ZoneId} with the same conversion service the MVC binder uses. What
 * is pinned here is that a bad value never surfaces as the raw exception
 * text: Spring reports an unknown id through its default {@code ZoneIdEditor}
 * as a "methodInvocation" error, a code the bundles must know about.
 */
class EditProfileFormBindingTest {

    private ResourceBundleMessageSource messageSource;

    @BeforeEach
    void setUp() {
        messageSource = new ResourceBundleMessageSource();
        messageSource.setBasenames("i18n/messages");
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setFallbackToSystemLocale(false);
    }

    private DataBinder bind(final String timezone) {
        final DataBinder binder = new DataBinder(new EditProfileForm(), "editProfileForm");
        binder.setConversionService(new DefaultFormattingConversionService());
        final MutablePropertyValues values = new MutablePropertyValues();
        values.add("timezone", timezone);
        binder.bind(values);
        return binder;
    }

    @Test
    void aRegionIdBindsToTheZoneItself() {
        final DataBinder binder = bind("Europe/Madrid");

        assertEquals(ZoneId.of("Europe/Madrid"), ((EditProfileForm) binder.getTarget()).getTimezone());
        assertEquals(0, binder.getBindingResult().getErrorCount());
    }

    @ValueSource(strings = {"Mars/Olympus_Mons", "", "not a zone"})
    @ParameterizedTest
    void anUnknownIdIsReportedWithTheBundlesMessageNotTheExceptionText(final String value) {
        final FieldError error = bind(value).getBindingResult().getFieldError("timezone");

        assertNotNull(error);
        assertEquals("Elegí tu zona horaria de la lista.", messageSource.getMessage(error, Locale.of("es")));
        assertEquals("Pick your time zone from the list.", messageSource.getMessage(error, Locale.ENGLISH));
    }
}
