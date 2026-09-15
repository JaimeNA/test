package ar.edu.itba.paw.webapp.form;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * No custom message="..." lives in the form/validator classes (T5.3):
 * Spring itself builds an error code per violation (e.g.
 * "NotBlank.registerForm.name", or just "NotBlank.email" when a field is
 * shared, unqualified, across forms on purpose) and {@code <form:errors>}
 * resolves that code against messages.properties, in the request's locale.
 *
 * This test exercises exactly that resolution path — the real
 * LocalValidatorFactoryBean Spring wires for @Valid, and the real
 * ResourceBundleMessageSource WebConfig configures — without a servlet
 * container, so it runs where a real browser smoke test currently can't
 * (no local Postgres in this environment).
 */
class ValidationMessagesTest {

    private LocalValidatorFactoryBean validator;
    private ResourceBundleMessageSource messageSource;

    @BeforeEach
    void setUp() {
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        messageSource = new ResourceBundleMessageSource();
        messageSource.setBasenames("i18n/messages");
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setFallbackToSystemLocale(false);
    }

    private FieldError fieldErrorOn(final Object form, final String objectName, final String field) {
        final BeanPropertyBindingResult errors = new BeanPropertyBindingResult(form, objectName);
        validator.validate(form, errors);
        final FieldError error = errors.getFieldError(field);
        assertNotNull(error, () -> "expected a violation on " + field);
        return error;
    }

    private void assertResolvesInBothLocales(final FieldError error, final String expectedEs, final String expectedEn) {
        assertEquals(expectedEs, messageSource.getMessage(error, new Locale("es")));
        assertEquals(expectedEn, messageSource.getMessage(error, Locale.ENGLISH));
    }

    @Test
    void registerFormBlankNameResolvesInBothLocales() {
        final RegisterForm form = new RegisterForm();
        form.setEmail("ana@mail.com");
        form.setPassword("Abcdefg1");
        form.setConfirmPassword("Abcdefg1");

        final FieldError error = fieldErrorOn(form, "registerForm", "name");

        assertResolvesInBothLocales(error, "El nombre no puede estar en blanco.", "Name cannot be blank.");
    }

    @Test
    void registerFormMismatchedPasswordsResolvesViaFieldMatch() {
        final RegisterForm form = new RegisterForm();
        form.setName("Ana Pérez");
        form.setEmail("ana@mail.com");
        form.setPassword("Abcdefg1");
        form.setConfirmPassword("Different1A");

        final FieldError error = fieldErrorOn(form, "registerForm", "confirmPassword");

        assertResolvesInBothLocales(error, "Las contraseñas no coinciden.", "Passwords do not match.");
    }

    @Test
    void loginFormBlankEmailResolvesViaTheSharedField() {
        final LoginForm form = new LoginForm();
        form.setPassword("Abcdefg1");

        final FieldError error = fieldErrorOn(form, "loginForm", "email");

        assertResolvesInBothLocales(error,
                "La dirección de correo electrónico no puede estar en blanco.", "Email address cannot be blank.");
    }

    @Test
    void tutorProfileFormMissingHourlyRateResolvesViaTheUnqualifiedField() {
        final TutorProfileForm form = new TutorProfileForm();

        final FieldError error = fieldErrorOn(form, "tutorProfileForm", "hourlyRate");

        assertResolvesInBothLocales(error, "Ingresá tu precio por hora.", "Enter your hourly rate.");
    }

    @Test
    void changePasswordFormMismatchedPasswordsResolvesViaFieldMatch() {
        final ChangePasswordForm form = new ChangePasswordForm();
        form.setCurrentPassword("Current1A");
        form.setNewPassword("Abcdefg1");
        form.setConfirmNewPassword("Different1A");

        final FieldError error = fieldErrorOn(form, "changePasswordForm", "confirmNewPassword");

        assertResolvesInBothLocales(error, "Las contraseñas no coinciden.", "Passwords do not match.");
    }

    @Test
    void changePasswordFormBlankCurrentPasswordResolvesByItsOwnField() {
        final ChangePasswordForm form = new ChangePasswordForm();
        form.setNewPassword("Abcdefg1");
        form.setConfirmNewPassword("Abcdefg1");

        final FieldError error = fieldErrorOn(form, "changePasswordForm", "currentPassword");

        assertResolvesInBothLocales(error,
                "Ingresá tu contraseña actual.", "Enter your current password.");
    }

    @Test
    void editProfileFormBlankNameResolvesQualifiedByForm() {
        final EditProfileForm form = new EditProfileForm();
        form.setLocale("es");
        form.setTimezone(ar.edu.itba.paw.model.User.DEFAULT_TIMEZONE);

        final FieldError error = fieldErrorOn(form, "editProfileForm", "name");

        assertResolvesInBothLocales(error,
                "Ingresá tu nombre y apellido.", "Enter your first and last name.");
    }

    /** A fixed offset binds to a ZoneId, so the region check is what keeps it out of the profile. */
    @Test
    void editProfileFormNonRegionTimezoneResolvesViaRegionTimeZone() {
        final EditProfileForm form = new EditProfileForm();
        form.setName("Ana");
        form.setLocale("es");
        form.setTimezone(java.time.ZoneId.of("+03:00"));

        final FieldError error = fieldErrorOn(form, "editProfileForm", "timezone");

        assertResolvesInBothLocales(error,
                "Elegí tu zona horaria de la lista.", "Pick your time zone from the list.");
    }

    /** The cap is an attribute of the constraint, so the message reads it instead of repeating the number. */
    @Test
    void reservationFormTooLongARunResolvesViaMaxDurationWithTheCapInterpolated() {
        final ReservationForm form = new ReservationForm();
        form.setLanguage(ar.edu.itba.paw.model.Language.EN);
        form.setDate(java.time.LocalDate.of(2026, 9, 14));
        form.setFromSlot(18);
        form.setToSlot(18 + ReservationForm.MAX_HOURS * 2 + 1);

        final FieldError error = fieldErrorOn(form, "reservationForm", "toSlot");

        assertResolvesInBothLocales(error,
                "La clase no puede durar más de 3 horas.", "A class cannot last more than 3 hours.");
    }

    @Test
    void reservationFormMissingDateResolvesQualifiedByForm() {
        final ReservationForm form = new ReservationForm();
        form.setLanguage(ar.edu.itba.paw.model.Language.EN);
        form.setFromSlot(18);
        form.setToSlot(20);

        final FieldError error = fieldErrorOn(form, "reservationForm", "date");

        assertResolvesInBothLocales(error,
                "Elegí en el calendario el día de la clase.", "Pick on the calendar the day of the class.");
    }

    @Test
    void studentLanguageFormNullLevelResolvesByLeafFieldName() {
        final StudentLanguageForm form = new StudentLanguageForm();
        form.setLanguage(ar.edu.itba.paw.model.Language.EN);

        final FieldError error = fieldErrorOn(form, "studentLanguageForm", "level");

        assertResolvesInBothLocales(error, "Elegí un nivel.", "Pick a level.");
    }

    @Test
    void tutorLanguageFormNullLanguageResolvesByLeafFieldName() {
        // Standalone, not nested under TutorProfileForm.languages[i]: proves
        // the plain "NotNull.language" tier resolves regardless of the
        // parent's object name — the same tier Spring falls back to for the
        // nested case, which a servlet-less test can't reach directly.
        final TutorLanguageForm form = new TutorLanguageForm();
        form.setMinLevel(ar.edu.itba.paw.model.ProficiencyLevel.A1);
        form.setMaxLevel(ar.edu.itba.paw.model.ProficiencyLevel.C2);

        final FieldError error = fieldErrorOn(form, "tutorLanguageForm", "language");

        assertResolvesInBothLocales(error, "Elegí un idioma.", "Pick a language.");
    }
}
