package ar.edu.itba.paw.webapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.exceptions.AlreadyTutorException;
import ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.webapp.form.RegisterForm;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void duplicateStudentLanguageIsHandledWithoutThrowing() {
        // Same "the form only offers valid combos, this means tampering"
        // category as neighborhoodNotFound: a plain 400, no body.
        assertDoesNotThrow(() -> handler.duplicateStudentLanguage(new DuplicateStudentLanguageException(Language.EN)));
    }

    // Regression test: this used to be an uncaught exception (500 on
    // /register) because nothing mapped it — and the first fix for that
    // (a @ModelAttribute-bound parameter, like a normal controller method
    // would take) was itself broken: Spring's ExceptionHandlerExceptionResolver
    // has no resolver for that parameter type and fails with "No suitable
    // resolver", silently letting the original exception through as a 500.
    // A plain call to the method here would not have caught that — Spring's
    // own argument resolution is what was missing — so this goes through a
    // real MockHttpServletRequest to exercise the same binding path MVC does.
    @Test
    void emailAlreadyRegisteredReShowsTheRegisterFormWithAFieldError() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("name", "Juan");
        request.addParameter("email", "taken@parla.com");

        final ModelAndView mav = handler.emailAlreadyRegistered(request);

        assertEquals("register", mav.getViewName());
        final RegisterForm form = (RegisterForm) mav.getModel().get("registerForm");
        assertEquals("taken@parla.com", form.getEmail());
        final Errors errors = (Errors) mav.getModel().get(BindingResult.MODEL_KEY_PREFIX + "registerForm");
        assertTrue(errors.hasFieldErrors("email"));
    }

    // Regression test: tutor_profiles.tutor_id has no surrogate key, so a
    // second publish reached the DAO and crashed with a 500
    // (DuplicateKeyException) before AlreadyTutorException existed.
    @Test
    void alreadyTutorRedirectsToTheEditPage() {
        final ModelAndView mav = handler.alreadyTutor();

        assertEquals("redirect:/tutor/profile/edit", mav.getViewName());
    }

    @Test
    void incorrectPasswordRedirectsToProfileWithAFlashError() {
        final RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        final ModelAndView mav = handler.currentPasswordIncorrect(
                new IncorrectPasswordException(1L), redirectAttributes);

        assertEquals("redirect:/profile", mav.getViewName());
        assertEquals(Boolean.TRUE, redirectAttributes.getFlashAttributes().get("passwordError"));
        assertEquals("password", redirectAttributes.getFlashAttributes().get("activeTab"));
    }
}
