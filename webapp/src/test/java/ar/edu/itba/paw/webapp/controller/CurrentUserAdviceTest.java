package ar.edu.itba.paw.webapp.controller;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CurrentUserAdviceTest {

    private final CurrentUserAdvice advice = new CurrentUserAdvice();

    @Test
    void returnsTheUnderlyingUserWhenLoggedIn() {
        final User user = new User(1L, "ana@mail.com", "hash", "Ana", null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now());
        final PawUserDetails principal = new PawUserDetails(user, java.util.List.of());

        assertEquals(user, advice.currentUser(principal));
    }

    @Test
    void returnsNullWhenAnonymous() {
        assertNull(advice.currentUser(null));
    }
}
