package ar.edu.itba.paw.webapp.controller;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;
import ar.edu.itba.paw.webapp.form.RegisterForm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserControllerTest {

    private static final User CREATED_USER = new User(1L, "new@mail.com", "hash", "New User", null, "es",
            User.DEFAULT_TIMEZONE, OffsetDateTime.now());

    /** Only create() matters here: registration is the only thing UserController calls on the service. */
    private static final class FakeUserService implements UserService {
        @Override
        public User create(final String email, final String name, final String password, final String locale,
                            final ZoneId timezone) {
            return CREATED_USER;
        }

        @Override
        public Optional<User> findByEmail(final String email) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Optional<User> findById(final long id) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public void updateProfile(final long userId, final String name, final String description,
                                   final String locale, final ZoneId timezone) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public void updateProfile(final long userId, final String name, final String description,
                                   final String locale, final ZoneId timezone, final byte[] profilePhoto,
                                   final Language nativeLanguage, final List<StudentLanguage> languages) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public List<StudentLanguage> getLanguages(final long userId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public void changePassword(final long userId, final String currentPassword, final String newPassword) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Boolean isPasswordEmpty(final User usr) {
            throw new UnsupportedOperationException("not needed by these tests");
        }
    }

    /** Stands in for PawUserDetailsService: same contract, no DB behind it. */
    private static final class FakeUserDetailsService implements UserDetailsService {
        @Override
        public UserDetails loadUserByUsername(final String email) {
            if (!CREATED_USER.getEmail().equals(email)) {
                throw new UsernameNotFoundException(email);
            }
            return new PawUserDetails(CREATED_USER, List.of("ROLE_STUDENT"));
        }
    }

    private final UserController controller = new UserController(new FakeUserService(), new FakeUserDetailsService());

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private RegisterForm validForm() {
        final RegisterForm form = new RegisterForm();
        form.setName("New User");
        form.setEmail(CREATED_USER.getEmail());
        form.setPassword("Password1");
        form.setConfirmPassword("Password1");
        return form;
    }

    private BindingResult noErrors(final Object form, final String name) {
        return new BeanPropertyBindingResult(form, name);
    }

    @Test
    void registeringLogsTheNewUserInAndRedirectsHomeInsteadOfToLogin() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        // Simulates the session the earlier GET /register already opened -
        // exactly the session id a fixation attack would rely on surviving.
        final String sessionIdBeforeRegistering = request.getSession().getId();

        final ModelAndView mv = controller.createUser(
                validForm(), noErrors(validForm(), "registerForm"), ZoneId.of("UTC"), request);

        assertEquals("redirect:/", mv.getViewName());

        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertTrue(authentication.isAuthenticated());
        assertEquals(CREATED_USER.getEmail(), ((PawUserDetails) authentication.getPrincipal()).getUser().getEmail());
        assertNotEquals(sessionIdBeforeRegistering, request.getSession().getId());
    }

    @Test
    void aRegistrationFormWithErrorsNeitherLogsInNorLeavesTheRegisterPage() {
        final RegisterForm form = validForm();
        final BindingResult errors = noErrors(form, "registerForm");
        errors.rejectValue("email", "Email.invalid");

        final ModelAndView mv = controller.createUser(form, errors, ZoneId.of("UTC"), new MockHttpServletRequest());

        assertEquals("register", mv.getViewName());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
