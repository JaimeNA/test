package ar.edu.itba.paw.webapp.controller;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;
import ar.edu.itba.paw.webapp.form.ChangePasswordForm;
import ar.edu.itba.paw.webapp.form.EditProfileForm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileControllerTest {

    private static final long USER_ID = 1L;
    private static final User CURRENT_USER = new User(USER_ID, "ana@mail.com", "hash", "Ana", "bio", "es",
            "America/Argentina/Buenos_Aires", OffsetDateTime.now());

    /** Same fake-over-mock choice as UserServiceImplTest: real state, no verify(). */
    private static final class FakeUserService implements UserService {
        private Long updateProfileCalledWithUserId;
        private String updateProfileCalledWithName;
        private IncorrectPasswordException changePasswordFailsWith;
        private boolean changePasswordCalled;

        @Override
        public User create(final String email, final String name, final String password, final String locale) {
            throw new UnsupportedOperationException("not needed by these tests");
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
        public User getOrCreate(final String email, final String name, final String password, final String locale) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public void updateProfile(final long userId, final String name, final String description,
                                   final String locale, final String timezone) {
            this.updateProfileCalledWithUserId = userId;
            this.updateProfileCalledWithName = name;
        }

        @Override
        public void updateProfile(final long userId, final String name, final String description,
                                   final String locale, final String timezone, final byte[] profilePhoto,
                                   final Language nativeLanguage, final List<StudentLanguage> languages) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public void changePassword(final long userId, final String currentPassword, final String newPassword) {
            this.changePasswordCalled = true;
            if (changePasswordFailsWith != null) {
                throw changePasswordFailsWith;
            }
        }
    }

    private final FakeUserService userService = new FakeUserService();
    private final ProfileController controller = new ProfileController(userService);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(final User user) {
        final PawUserDetails principal = new PawUserDetails(user, List.of("ROLE_STUDENT"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private BindingResult noErrors(final Object form, final String name) {
        return new BeanPropertyBindingResult(form, name);
    }

    @Test
    void changePasswordFormProducerReturnsAFreshEmptyFormOnEveryRequest() {
        // profile.jsp renders both panels on every request this controller
        // handles (GET /profile, and the error path of either POST), so both
        // model attributes must exist regardless of which endpoint ran —
        // not just the one whose form a request actually submitted.
        assertNull(controller.changePasswordForm().getCurrentPassword());
    }

    @Test
    void updateProfileCallsTheServiceAndRedirectsBackToProfile() {
        authenticateAs(CURRENT_USER);
        final EditProfileForm form = EditProfileForm.of(CURRENT_USER);
        form.setName("New Name");

        final ModelAndView mav = controller.updateProfile(form, noErrors(form, "editProfileForm"), CURRENT_USER);

        assertEquals(USER_ID, userService.updateProfileCalledWithUserId);
        assertEquals("New Name", userService.updateProfileCalledWithName);
        assertEquals("redirect:/profile", mav.getViewName());
    }

    @Test
    void updateProfileRefreshesTheSessionPrincipalWithTheNewName() {
        authenticateAs(CURRENT_USER);
        final EditProfileForm form = EditProfileForm.of(CURRENT_USER);
        form.setName("New Name");

        controller.updateProfile(form, noErrors(form, "editProfileForm"), CURRENT_USER);

        final Authentication refreshed = SecurityContextHolder.getContext().getAuthentication();
        final User principalUser = ((PawUserDetails) refreshed.getPrincipal()).getUser();
        assertEquals("New Name", principalUser.getName());
    }

    @Test
    void updateProfileWithBindingErrorsReturnsToTheSameViewWithoutCallingTheService() {
        authenticateAs(CURRENT_USER);
        final EditProfileForm form = EditProfileForm.of(CURRENT_USER);
        final BindingResult errors = noErrors(form, "editProfileForm");
        errors.rejectValue("name", "NotBlank");

        final ModelAndView mav = controller.updateProfile(form, errors, CURRENT_USER);

        assertNull(userService.updateProfileCalledWithUserId);
        assertEquals("profile", mav.getViewName());
    }

    @Test
    void changePasswordCallsTheServiceAndRedirectsBackToProfile() {
        final ChangePasswordForm form = new ChangePasswordForm();
        form.setCurrentPassword("Current1A");
        form.setNewPassword("Newpass1A");
        form.setConfirmNewPassword("Newpass1A");

        final ModelAndView mav = controller.changePassword(form, noErrors(form, "changePasswordForm"), CURRENT_USER);

        assertTrue(userService.changePasswordCalled);
        assertEquals("redirect:/profile", mav.getViewName());
    }

    @Test
    void changePasswordWithBindingErrorsReturnsToTheSameViewWithoutCallingTheService() {
        final ChangePasswordForm form = new ChangePasswordForm();
        final BindingResult errors = noErrors(form, "changePasswordForm");
        errors.rejectValue("newPassword", "NotBlank");

        final ModelAndView mav = controller.changePassword(form, errors, CURRENT_USER);

        assertFalse(userService.changePasswordCalled);
        assertEquals("profile", mav.getViewName());
        assertEquals("password", mav.getModel().get("activeTab"));
    }

    @Test
    void changePasswordPropagatesIncorrectPasswordToTheCaller() {
        userService.changePasswordFailsWith = new IncorrectPasswordException(USER_ID);
        final ChangePasswordForm form = new ChangePasswordForm();
        form.setCurrentPassword("Wrong1A");
        form.setNewPassword("Newpass1A");
        form.setConfirmNewPassword("Newpass1A");

        assertThrows(IncorrectPasswordException.class,
                () -> controller.changePassword(form, noErrors(form, "changePasswordForm"), CURRENT_USER));
    }
}
