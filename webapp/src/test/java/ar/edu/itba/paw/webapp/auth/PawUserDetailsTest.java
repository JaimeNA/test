package ar.edu.itba.paw.webapp.auth;

import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import ar.edu.itba.paw.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PawUserDetailsTest {

    private static User user() {
        return new User(1L, "student@mail.com", "hash", "Ana", null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now());
    }

    @Test
    void aUserWithNoRolesHasNoAuthorities() {
        final PawUserDetails details = new PawUserDetails(user(), List.of());

        assertTrue(details.getAuthorities().isEmpty());
    }

    @Test
    void authoritiesMatchTheGivenRoleNames() {
        final PawUserDetails details = new PawUserDetails(user(), List.of("ROLE_STUDENT", "ROLE_TUTOR"));

        final List<String> authorityNames = details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        assertEquals(2, authorityNames.size());
        assertTrue(authorityNames.containsAll(List.of("ROLE_STUDENT", "ROLE_TUTOR")));
    }
}
