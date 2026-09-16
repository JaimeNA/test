package ar.edu.itba.paw.webapp.controller;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationWithCounterpart;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;
import ar.edu.itba.paw.webapp.form.ChangePasswordForm;
import ar.edu.itba.paw.webapp.form.EditProfileForm;
import ar.edu.itba.paw.webapp.form.StudentLanguageForm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileControllerTest {

    private static final long USER_ID = 1L;
    private static final User CURRENT_USER = new User(USER_ID, "ana@mail.com", "hash", "Ana", "bio", "es",
            "America/Argentina/Buenos_Aires", OffsetDateTime.now());

    /**
     * Same fake-over-mock choice as UserServiceImplTest: real state, no
     * verify(). {@code stored} plays the DB row: the 8-arg updateProfile
     * mutates it the way the real service would, so a follow-up findById
     * (what refreshSessionPrincipal calls) sees the change — without that,
     * a test could only prove the controller *called* the service, never
     * that the session actually gets the fresh user back.
     */
    private static final class FakeUserService implements UserService {
        private User stored = CURRENT_USER;
        private boolean updateProfileCalled;
        private byte[] updateProfileCalledWithPhoto;
        private Language updateProfileCalledWithNativeLanguage;
        private List<StudentLanguage> updateProfileCalledWithLanguages;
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
            return Optional.of(stored);
        }

        @Override
        public void updateProfile(final long userId, final String name, final String description,
                                   final String locale, final String timezone) {
            throw new UnsupportedOperationException("the controller only calls the 8-arg overload");
        }

        @Override
        public void updateProfile(final long userId, final String name, final String description,
                                   final String locale, final String timezone, final byte[] profilePhoto,
                                   final Language nativeLanguage, final List<StudentLanguage> languages) {
            this.updateProfileCalled = true;
            this.updateProfileCalledWithPhoto = profilePhoto;
            this.updateProfileCalledWithNativeLanguage = nativeLanguage;
            this.updateProfileCalledWithLanguages = languages;

            // Not a ternary: Long ?: long forces Java to unbox the Long branch
            // unconditionally, throwing NPE exactly when there is no existing photo.
            final Long profileImageId;
            if (profilePhoto == null || profilePhoto.length == 0) {
                profileImageId = stored.getProfileImageId();
            } else {
                profileImageId = 999L;
            }
            stored = new User(stored.getUserId(), stored.getEmail(), stored.getPassword(), name, description,
                    locale, timezone, stored.getCreatedAt(), profileImageId, nativeLanguage);
        }

        private List<StudentLanguage> languages = List.of();

        @Override
        public List<StudentLanguage> getLanguages(final long userId) {
            return languages;
        }

        @Override
        public void changePassword(final long userId, final String currentPassword, final String newPassword) {
            this.changePasswordCalled = true;
            if (changePasswordFailsWith != null) {
                throw changePasswordFailsWith;
            }
        }

        @Override
        public Boolean isPasswordEmpty(User usr) {
            return false;
        }
    }

    /** Only getByStudentIdWithTutorName matters here: MyClassesView's own tests cover the rest. */
    private static final class EmptyReservationService implements ReservationService {
        @Override
        public Reservation createReservation(final long tutorId, final long studentId, final Language language,
                                              final java.time.OffsetDateTime timeStart, final java.time.OffsetDateTime timeEnd) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Reservation getById(final long reservationId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public List<Reservation> getByTutorId(final long tutorId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public List<Reservation> getActiveByTutorId(final long tutorId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public boolean[][] getBookedGridByTutorId(final long tutorId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public List<Reservation> getByStudentId(final long studentId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public List<ReservationWithCounterpart> getByStudentIdWithTutorName(final long studentId) {
            return List.of();
        }

        @Override
        public List<ReservationWithCounterpart> getByTutorIdWithStudentName(final long tutorId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Reservation cancelByTutor(final long reservationId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Reservation cancelByStudent(final long reservationId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Reservation confirmReservation(final long reservationId) {
            throw new UnsupportedOperationException("not needed by these tests");
        }
    }

    private final FakeUserService userService = new FakeUserService();
    private final ProfileController controller =
            new ProfileController(userService, new SessionPrincipalRefresher(),
                    new MyClassesView(new EmptyReservationService()));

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
    void editProfileFormProducerPrefillsTheLearningLanguagesFromTheService() {
        userService.languages = List.of(new StudentLanguage(USER_ID, Language.EN, ProficiencyLevel.B2, "Viajar"));

        final EditProfileForm form = controller.editProfileForm(CURRENT_USER);

        assertEquals(1, form.getLanguages().size());
        assertEquals(Language.EN, form.getLanguages().get(0).getLanguage());
        assertEquals(ProficiencyLevel.B2, form.getLanguages().get(0).getLevel());
        assertEquals("Viajar", form.getLanguages().get(0).getGoal());
    }

    @Test
    void updateProfileCallsTheServiceWithThePhotoNativeLanguageAndLanguages() {
        authenticateAs(CURRENT_USER);
        final EditProfileForm form = EditProfileForm.of(CURRENT_USER);
        form.setName("New Name");
        form.setNativeLanguage(Language.PT);
        final StudentLanguageForm languageForm = new StudentLanguageForm();
        languageForm.setLanguage(Language.EN);
        languageForm.setLevel(ProficiencyLevel.B2);
        form.setLanguages(List.of(languageForm));

        final ModelAndView mav = controller.updateProfile(form, noErrors(form, "editProfileForm"), CURRENT_USER);

        assertTrue(userService.updateProfileCalled);
        assertEquals(Language.PT, userService.updateProfileCalledWithNativeLanguage);
        assertEquals(1, userService.updateProfileCalledWithLanguages.size());
        assertEquals(USER_ID, userService.updateProfileCalledWithLanguages.get(0).getStudentId());
        assertEquals(Language.EN, userService.updateProfileCalledWithLanguages.get(0).getLanguage());
        assertNull(userService.updateProfileCalledWithPhoto);
        assertEquals("redirect:/profile", mav.getViewName());
    }

    @Test
    void updateProfileRefreshesTheSessionPrincipalWithTheFreshUser() {
        authenticateAs(CURRENT_USER);
        final EditProfileForm form = EditProfileForm.of(CURRENT_USER);
        form.setName("New Name");
        form.setNativeLanguage(Language.PT);

        controller.updateProfile(form, noErrors(form, "editProfileForm"), CURRENT_USER);

        final Authentication refreshed = SecurityContextHolder.getContext().getAuthentication();
        final User principalUser = ((PawUserDetails) refreshed.getPrincipal()).getUser();
        assertEquals("New Name", principalUser.getName());
        assertEquals(Language.PT, principalUser.getNativeLanguage());
    }

    @Test
    void updateProfileWithBindingErrorsReturnsToTheSameViewWithoutCallingTheService() {
        authenticateAs(CURRENT_USER);
        final EditProfileForm form = EditProfileForm.of(CURRENT_USER);
        final BindingResult errors = noErrors(form, "editProfileForm");
        errors.rejectValue("name", "NotBlank");

        final ModelAndView mav = controller.updateProfile(form, errors, CURRENT_USER);

        assertFalse(userService.updateProfileCalled);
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
