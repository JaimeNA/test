package ar.edu.itba.paw.webapp.config;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.stereotype.Service;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Proves the @PreAuthorize("hasPermission(...)") -> PawPermissionEvaluator
 * wiring actually runs, end to end, through Spring's method security proxy.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MethodSecurityConfigTest.TestConfig.class)
class MethodSecurityConfigTest {

    private static final long RESERVATION_ID = 5L;
    private static final long STUDENT_ID = 1L;
    private static final long SOMEONE_ELSE_ID = 99L;

    @Configuration
    @Import({MethodSecurityConfig.class})
    static class TestConfig {

        @Bean
        public ar.edu.itba.paw.webapp.auth.PawPermissionEvaluator pawPermissionEvaluator() {
            final ReservationService reservationService = mock(ReservationService.class);
            when(reservationService.getById(RESERVATION_ID)).thenReturn(new Reservation(
                    RESERVATION_ID, 2L, STUDENT_ID, Language.EN, null,
                    OffsetDateTime.now(), OffsetDateTime.now().plusHours(1), "PENDING",
                    java.math.BigDecimal.TEN, "ARS", OffsetDateTime.now(), null));
            return new ar.edu.itba.paw.webapp.auth.PawPermissionEvaluator(reservationService);
        }

        @Bean
        public GuardedAction guardedAction() {
            return new GuardedAction();
        }
    }

    static class GuardedAction {
        @PreAuthorize("hasPermission(#reservationId, 'reservation', 'student')")
        public String cancelAsStudent(final long reservationId) {
            return "cancelled";
        }
    }

    @Autowired
    private GuardedAction guardedAction;

    private static void authenticateAs(final long userId) {
        final User user = new User(userId, "u" + userId + "@mail.com", "hash", "Name", null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now());
        final var auth = new UsernamePasswordAuthenticationToken(new PawUserDetails(user, java.util.List.of()), null);
        SecurityContextHolder.setContext(new SecurityContextImpl(auth));
    }

    @Test
    void theOwningStudentCanCallTheGuardedAction() {
        authenticateAs(STUDENT_ID);

        assertEquals("cancelled", guardedAction.cancelAsStudent(RESERVATION_ID));
    }

    @Test
    void someoneElseIsDenied() {
        authenticateAs(SOMEONE_ELSE_ID);

        assertThrows(AccessDeniedException.class, () -> guardedAction.cancelAsStudent(RESERVATION_ID));
    }
}
