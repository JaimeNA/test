package ar.edu.itba.paw.services;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.model.exceptions.InvalidVerificationTokenException;
import ar.edu.itba.paw.model.exceptions.InvalidPasswordTokenException;
import ar.edu.itba.paw.model.exceptions.UserAlreadyVerifiedException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.persistence.UserDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final long USER_ID = 1L;
    private static final String EMAIL = "student@mail.com";
    private static final String NAME = "Ana";
    private static final String RAW_PASSWORD = "Str0ngPass!";
    private static final String HASHED_PASSWORD = "hashed";
    private static final AppLocale LOCALE = AppLocale.ES;
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final long PHOTO_ID = 7L;
    private static final String VERIFICATION_TOKEN = "verification-token-value";
    private static final long VERIFICATION_TOKEN_ID = 9L;

    @Mock
    private UserDao userDao;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RoleService roleService;

    @Mock
    private ImageService imageService;

    @Mock
    private TokenService tokenService;

    @Mock
    private EmailService emailService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private UserServiceImpl userService;

    private static User persistedUser() {
        return persistedUserWithRoles(EnumSet.of(Role.STUDENT));
    }

    private static User persistedUserWithRoles(final java.util.Set<Role> roles) {
        return new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now(), null, null, roles, true, NotificationPreferences.allEnabled());
    }

    /**
     * The DAO is stubbed on the hashed password: the service must never
     * persist the raw one. create's return value carries the STUDENT role.
     */
    @Test
    void createHashesThePasswordAndReturnsTheUserWithTheStudentRole() {
        // Arrange
        final User studentUser = persistedUser();
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null))
                .thenReturn(studentUser);
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(studentUser));

        // Act
        final User created = userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null);

        // Assert
        assertEquals(studentUser, created);
        assertEquals(EnumSet.of(Role.STUDENT), created.getRoles());
    }

    /** The account is created in the zone the visitor signed up in, not in the default. */
    @Test
    void createKeepsTheZoneTheVisitorSignedUpIn() {
        // Arrange
        final User madridUser = new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, MADRID,
                OffsetDateTime.now(), true);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, MADRID, null)).thenReturn(madridUser);
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(madridUser));

        // Act
        final User created = userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, MADRID, null);

        // Assert
        assertEquals(MADRID, created.getTimezone());
    }

    /**
     * The DAO is stubbed on the normalized address only: if the service
     * passed the typed one through, the stub would not match and create
     * would return null.
     */
    @Test
    void createStoresTheEmailNormalized() {
        // Arrange
        final User studentUser = persistedUser();
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null))
                .thenReturn(studentUser);
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(studentUser));

        // Act
        final User created = userService.create(" Student@Mail.COM ", NAME, RAW_PASSWORD, LOCALE,
                User.DEFAULT_TIMEZONE, null);

        // Assert
        assertEquals(studentUser, created);
    }

    /** Also the login lookup: the account is found whatever case the address is typed in. */
    @ParameterizedTest
    @ValueSource(strings = {"STUDENT@MAIL.COM", "Student@Mail.com", " student@mail.com "})
    void findByEmailFindsTheAccountRegardlessOfCase(final String typedEmail) {
        // Arrange
        when(userDao.findByEmail(EMAIL)).thenReturn(Optional.of(persistedUser()));

        // Act
        final Optional<User> found = userService.findByEmail(typedEmail);

        // Assert
        assertEquals(Optional.of(persistedUser()), found);
    }

    @Test
    void createThrowsWhenTheEmailIsAlreadyRegistered() {
        // Arrange
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null))
                .thenThrow(new DuplicateKeyException("dup"));

        // Act
        final EmailAlreadyRegisteredException thrown = assertThrows(EmailAlreadyRegisteredException.class,
                () -> userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null));

        // Assert
        assertEquals(EMAIL, thrown.getEmail());
    }

    /**
     * imageService.store is stubbed on the exact photo: under STRICT_STUBS an
     * unused stub fails the test, so the photo is stored before the row is
     * re-read; and the User returned is the re-read one.
     */
    @Test
    void updateProfilePhotoStoresThePhotoAndReturnsTheReloadedUser() {
        // Arrange
        final FileContentDTO photo = new FileContentDTO(new byte[] {1, 2, 3}, "image/png");
        final User current = new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now(), null, null, EnumSet.of(Role.STUDENT), true, NotificationPreferences.allEnabled());
        final User reloaded = new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now(), PHOTO_ID, null, EnumSet.of(Role.STUDENT), true, NotificationPreferences.allEnabled());
        when(imageService.store(photo)).thenReturn(new Image(PHOTO_ID, photo.getBytes(), photo.getContentType()));
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(current), Optional.of(reloaded));

        // Act
        final User updated = userService.updateProfilePhoto(USER_ID, photo);

        // Assert
        assertEquals(reloaded, updated);
        assertEquals(PHOTO_ID, updated.getProfileImageId());
        assertEquals(EnumSet.of(Role.STUDENT), updated.getRoles());
    }

    @Test
    void updateProfilePhotoThrowsWhenTheUserDoesNotExist() {
        // Arrange
        final FileContentDTO photo = new FileContentDTO(new byte[] {1, 2, 3}, "image/png");
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.updateProfilePhoto(USER_ID, photo));

        // Assert
        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    @Test
    void updateProfileWithPhotoAndLanguagesThrowsWhenTheUserDoesNotExist() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.updateProfile(USER_ID, NAME, LOCALE, User.DEFAULT_TIMEZONE, null,
                        null, List.of()));

        // Assert
        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    @Test
    void updateNotificationPreferencesThrowsWhenTheUserDoesNotExist() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.updateNotificationPreferences(USER_ID, NotificationPreferences.allEnabled()));

        // Assert
        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    /**
     * findById is stubbed to return the pre-edit user first (for the photo
     * fallback logic) and the reloaded one on the second call: the returned
     * User must be the latter, not a hand-built one, with its roles attached.
     */
    @Test
    void updateProfileReturnsTheReloadedUser() {
        // Arrange
        final User current = persistedUser();
        final User reloaded = new User(USER_ID, EMAIL, HASHED_PASSWORD, "New Name", null, LOCALE,
                User.DEFAULT_TIMEZONE, OffsetDateTime.now(), null, null, EnumSet.of(Role.STUDENT, Role.TUTOR),
                true, NotificationPreferences.allEnabled());
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(current), Optional.of(reloaded));

        // Act
        final User updated = userService.updateProfile(USER_ID, "New Name", LOCALE, User.DEFAULT_TIMEZONE,
                null, null, List.of());

        // Assert
        assertEquals("New Name", updated.getName());
        assertEquals(EnumSet.of(Role.STUDENT, Role.TUTOR), updated.getRoles());
    }

    @Test
    void findByIdReturnsTheRolesTheUserHolds() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(persistedUserWithRoles(EnumSet.of(Role.STUDENT, Role.TUTOR))));

        // Act
        final Optional<User> found = userService.findById(USER_ID);

        // Assert
        assertEquals(EnumSet.of(Role.STUDENT, Role.TUTOR), found.orElseThrow(AssertionError::new).getRoles());
    }

    @Test
    void findByEmailReturnsTheRolesTheUserHolds() {
        // Arrange
        when(userDao.findByEmail(EMAIL)).thenReturn(Optional.of(persistedUserWithRoles(EnumSet.of(Role.STUDENT))));

        // Act
        final Optional<User> found = userService.findByEmail(EMAIL);

        // Assert
        assertEquals(EnumSet.of(Role.STUDENT), found.orElseThrow(AssertionError::new).getRoles());
    }

    /** What comes back is the reloaded account with the new role included. */
    @Test
    void assignRoleReturnsTheUserWithItsRoles() {
        // Arrange
        final User withTutor = persistedUserWithRoles(EnumSet.of(Role.STUDENT, Role.TUTOR));
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(persistedUser()), Optional.of(withTutor));

        // Act
        final User updated = userService.assignRole(USER_ID, Role.TUTOR);

        // Assert
        assertEquals(withTutor, updated);
        assertEquals(EnumSet.of(Role.STUDENT, Role.TUTOR), updated.getRoles());
    }

    @Test
    void assignRoleThrowsWhenTheUserDoesNotExist() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.assignRole(USER_ID, Role.TUTOR));

        // Assert
        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    @Test
    void updateProfileRejectsARepeatedLanguage() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(persistedUser()));
        final List<StudentLanguage> repeated = List.of(
                new StudentLanguage(Language.EN, ProficiencyLevel.B2, null),
                new StudentLanguage(Language.EN, ProficiencyLevel.C1, null));

        // Act
        final DuplicateStudentLanguageException thrown = assertThrows(DuplicateStudentLanguageException.class,
                () -> userService.updateProfile(USER_ID, NAME, LOCALE, User.DEFAULT_TIMEZONE, null,
                        null, repeated));

        // Assert
        assertEquals(Language.EN, thrown.getLanguage());
    }

    @Test
    void changePasswordThrowsWhenTheCurrentPasswordDoesNotMatch() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(persistedUser()));
        when(passwordEncoder.matches("wrong-raw", HASHED_PASSWORD)).thenReturn(false);

        // Act
        final IncorrectPasswordException thrown = assertThrows(IncorrectPasswordException.class,
                () -> userService.changePassword(USER_ID, "wrong-raw", "new-raw"));

        // Assert
        assertEquals(USER_ID, thrown.getUserId());
    }

    /**
     * Regression: the controller refreshes the session principal with the
     * returned user, so it must carry the new hash, not the one it was read with.
     */
    @Test
    void changePasswordReturnsTheUserWithTheNewPassword() {
        // Arrange
        final String newHash = "new-hash";
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(persistedUser())).thenReturn(Optional.of(
                new User(USER_ID, EMAIL, newHash, NAME, null, LOCALE, User.DEFAULT_TIMEZONE, OffsetDateTime.now(), true)));
        when(passwordEncoder.matches("current-raw", HASHED_PASSWORD)).thenReturn(true);
        when(passwordEncoder.encode("new-raw")).thenReturn(newHash);

        // Act
        final User updated = userService.changePassword(USER_ID, "current-raw", "new-raw");

        // Assert
        assertEquals(newHash, updated.getPassword());
    }

    @Test
    void changePasswordThrowsWhenTheUserDoesNotExist() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.changePassword(USER_ID, "current-raw", "new-raw"));

        // Assert
        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    /**
     * Regression: resend pressed after verifying (a page reached with the back
     * button) used to send another email as if the account were not verified.
     */
    @Test
    void resendVerificationEmailThrowsWhenTheAccountIsAlreadyVerified() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(persistedUser()));

        // Act
        final UserAlreadyVerifiedException thrown = assertThrows(UserAlreadyVerifiedException.class,
                () -> userService.resendVerificationEmail(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getUserId());
    }

    @Test
    void resendVerificationEmailThrowsWhenTheUserDoesNotExist() {
        // Arrange
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.resendVerificationEmail(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    /**
     * verify() now returns the user (not void), reloaded with roles, so the
     * caller can log it in without a second DB read.
     */
    @Test
    void verifyReturnsTheReloadedUserWithRoles() {
        // Arrange
        final User verifiedUser = persistedUser();
        final Token verificationToken = new Token(verifiedUser, VERIFICATION_TOKEN,
            TokenType.VERIFICATION, Instant.now().plusSeconds(3600));
        when(tokenService.findByToken(VERIFICATION_TOKEN)).thenReturn(Optional.of(verificationToken));
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(verifiedUser));

        // Act
        final User verified = userService.verify(VERIFICATION_TOKEN);

        // Assert
        assertEquals(verifiedUser, verified);
        assertEquals(EnumSet.of(Role.STUDENT), verified.getRoles());
    }

    /**
     * Regression: a bad/expired token must make verify() fail with the
     * domain exception, not swallow it — no caller ever receives a User to
     * sign in with.
     */
    @Test
    void verifyPropagatesInvalidVerificationTokenExceptionForABadToken() {
        // Arrange
        when(tokenService.findByToken(VERIFICATION_TOKEN))
                .thenReturn(Optional.empty());

        // Act
        final InvalidVerificationTokenException thrown = assertThrows(InvalidVerificationTokenException.class,
                () -> userService.verify(VERIFICATION_TOKEN));

        // Assert
        assertEquals(VERIFICATION_TOKEN, thrown.getToken());
    }

    private static User userWithId(final long id) {
        return userWithIdAndRoles(id, EnumSet.noneOf(Role.class));
    }

    private static User userWithIdAndRoles(final long id, final java.util.Set<Role> roles) {
        return new User(id, "user" + id + "@mail.com", HASHED_PASSWORD, NAME, null, LOCALE, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now(), null, null, roles, true, NotificationPreferences.allEnabled());
    }

    @Test
    void findAdminsKeepsTheRoleServiceOrder() {
        // Arrange
        when(roleService.findUserIdsByRole(Role.ADMIN, 1, 20))
                .thenReturn(new PageDTO<>(List.of(5L, 2L), 1, 20, 2));
        when(userDao.findByIds(List.of(5L, 2L))).thenReturn(List.of(userWithId(2L), userWithId(5L)));

        // Act
        final PageDTO<User> page = userService.findAdmins(1, 20);

        // Assert
        assertEquals(List.of(5L, 2L), page.getItems().stream().map(User::getUserId).toList());
        assertEquals(2, page.getTotalItems());
    }

    @Test
    void findAdminsReturnsEmptyPageWhenNobodyHasTheRole() {
        // Arrange
        when(roleService.findUserIdsByRole(Role.ADMIN, 1, 20)).thenReturn(new PageDTO<>(List.of(), 1, 20, 0));

        // Act
        final PageDTO<User> page = userService.findAdmins(1, 20);

        // Assert
        assertTrue(page.getItems().isEmpty());
        assertEquals(0, page.getTotalItems());
    }

    @Test
    void makeAdminFindsTheUserRegardlessOfEmailCase() {
        // Arrange
        when(userDao.findByEmail("ana@mail.com"))
                .thenReturn(Optional.of(userWithIdAndRoles(3L, EnumSet.of(Role.ADMIN))));

        // Act
        final User result = userService.makeAdmin("  Ana@Mail.com ");

        // Assert
        assertEquals(3L, result.getUserId());
    }

    @Test
    void makeAdminReturnsTheUserWithoutChangesWhenAlreadyAdmin() {
        // Arrange
        when(userDao.findByEmail("ana@mail.com"))
                .thenReturn(Optional.of(userWithIdAndRoles(3L, EnumSet.of(Role.STUDENT, Role.ADMIN))));

        // Act
        final User result = userService.makeAdmin("ana@mail.com");

        // Assert
        assertEquals(3L, result.getUserId());
        assertTrue(result.getRoles().contains(Role.ADMIN));
    }

    @Test
    void makeAdminReturnsTheUserWithAdminRoleWhenNotYetAdmin() {
        // Arrange
        when(userDao.findByEmail("ana@mail.com")).thenReturn(Optional.of(userWithId(3L)));
        when(userDao.findById(3L)).thenReturn(Optional.of(userWithIdAndRoles(3L, EnumSet.of(Role.ADMIN))));

        // Act
        final User result = userService.makeAdmin("ana@mail.com");

        // Assert
        assertEquals(3L, result.getUserId());
        assertTrue(result.getRoles().contains(Role.ADMIN));
    }

    @Test
    void makeAdminThrowsWhenNoAccountHasThatEmail() {
        // Arrange
        when(userDao.findByEmail("ghost@mail.com")).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.makeAdmin("ghost@mail.com"));

        // Assert
        assertEquals("ghost@mail.com", thrown.getEmail());
    }
}
