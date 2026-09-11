package ar.edu.itba.paw.webapp.auth;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.RoleService;
import ar.edu.itba.paw.services.UserService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PawUserDetailsServiceTest {

    private static final long USER_ID = 1L;
    private static final String EMAIL = "student@mail.com";

    @Mock
    private UserService userService;

    @Mock
    private RoleService roleService;

    private PawUserDetailsService detailsService;

    @Test
    void loadsTheUserWithTheirRolesAsAuthorities() {
        detailsService = new PawUserDetailsService(userService, roleService);
        final User user = new User(USER_ID, EMAIL, "hash", "Ana", null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now());
        when(userService.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(roleService.findByUser(USER_ID)).thenReturn(List.of("ROLE_STUDENT"));

        final UserDetails details = detailsService.loadUserByUsername(EMAIL);

        assertEquals(EMAIL, details.getUsername());
        final List<String> authorityNames = details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        assertTrue(authorityNames.contains("ROLE_STUDENT"));
    }

    @Test
    void throwsWhenNoUserHasThatEmail() {
        detailsService = new PawUserDetailsService(userService, roleService);
        when(userService.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> detailsService.loadUserByUsername(EMAIL));
    }
}
