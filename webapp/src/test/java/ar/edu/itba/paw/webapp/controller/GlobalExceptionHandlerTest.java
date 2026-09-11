package ar.edu.itba.paw.webapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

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
