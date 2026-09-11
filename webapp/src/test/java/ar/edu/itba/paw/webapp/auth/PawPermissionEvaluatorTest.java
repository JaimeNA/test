package ar.edu.itba.paw.webapp.auth;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.ReservationService;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PawPermissionEvaluatorTest {

    private static final long RESERVATION_ID = 5L;
    private static final long STUDENT_ID = 1L;
    private static final long TUTOR_ID = 2L;
    private static final long SOMEONE_ELSE_ID = 99L;

    @Mock
    private ReservationService reservationService;

    private PawPermissionEvaluator evaluator;

    private static Authentication authenticationFor(final long userId) {
        final User user = new User(userId, "u" + userId + "@mail.com", "hash", "Name", null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now());
        return new UsernamePasswordAuthenticationToken(new PawUserDetails(user, java.util.List.of()), null);
    }

    private static Reservation reservation() {
        return new Reservation(RESERVATION_ID, TUTOR_ID, STUDENT_ID, Language.EN, null,
                OffsetDateTime.now(), OffsetDateTime.now().plusHours(1), "PENDING",
                java.math.BigDecimal.TEN, "ARS", OffsetDateTime.now(), null);
    }

    private void givenTheReservation() {
        evaluator = new PawPermissionEvaluator(reservationService);
        when(reservationService.getById(RESERVATION_ID)).thenReturn(reservation());
    }

    @Test
    void theStudentOfTheReservationHasStudentPermission() {
        givenTheReservation();

        assertTrue(evaluator.hasPermission(
                authenticationFor(STUDENT_ID), RESERVATION_ID, "reservation", "student"));
    }

    @Test
    void someoneElseDoesNotHaveStudentPermission() {
        givenTheReservation();

        assertFalse(evaluator.hasPermission(
                authenticationFor(SOMEONE_ELSE_ID), RESERVATION_ID, "reservation", "student"));
    }

    @Test
    void theTutorOfTheReservationHasTutorPermission() {
        givenTheReservation();

        assertTrue(evaluator.hasPermission(
                authenticationFor(TUTOR_ID), RESERVATION_ID, "reservation", "tutor"));
    }

    @Test
    void theStudentDoesNotHaveTutorPermissionOnTheirOwnReservation() {
        givenTheReservation();

        assertFalse(evaluator.hasPermission(
                authenticationFor(STUDENT_ID), RESERVATION_ID, "reservation", "tutor"));
    }

    @Test
    void aTutorProfileBelongsToTheUserWithThatSameId() {
        evaluator = new PawPermissionEvaluator(reservationService);

        assertTrue(evaluator.hasPermission(authenticationFor(TUTOR_ID), TUTOR_ID, "tutorProfile", "owner"));
        assertFalse(evaluator.hasPermission(authenticationFor(SOMEONE_ELSE_ID), TUTOR_ID, "tutorProfile", "owner"));
    }

    @Test
    void anUnknownTargetTypeIsNeverGrantedByDefaultDeny() {
        evaluator = new PawPermissionEvaluator(reservationService);

        assertFalse(evaluator.hasPermission(authenticationFor(STUDENT_ID), 1L, "somethingElse", "owner"));
    }
}
