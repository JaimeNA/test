package ar.edu.itba.paw.services;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageFormat;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.persistence.StudentLanguageDao;
import ar.edu.itba.paw.persistence.UserDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final long USER_ID = 1L;
    private static final String EMAIL = "student@mail.com";
    private static final String NAME = "Ana";
    private static final String RAW_PASSWORD = "Str0ngPass!";
    private static final String HASHED_PASSWORD = "hashed";
    private static final String LOCALE = "es";
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final long PHOTO_ID = 7L;

    @Mock
    private UserDao userDao;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    @Mock
    private RoleService roleService;

    @Mock
    private ImageService imageService;

    @Mock
    private StudentLanguageDao studentLanguageDao;

    @InjectMocks
    private UserServiceImpl userService;

    private static User persistedUser() {
        return new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now());
    }

    /** The DAO is stubbed on the hashed password: the service must never persist the raw one. */
    @Test
    void createHashesThePasswordAndReturnsThePersistedUser() {
        final User persisted = persistedUser();
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null)).thenReturn(persisted);

        final User created = userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null);

        assertEquals(persisted, created);
    }

    /** The account is created in the zone the visitor signed up in, not in the default. */
    @Test
    void createKeepsTheZoneTheVisitorSignedUpIn() {
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, MADRID, null)).thenReturn(
                new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, MADRID, OffsetDateTime.now()));

        final User created = userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, MADRID, null);

        assertEquals(MADRID, created.getTimezone());
    }

    @Test
    void createThrowsWhenTheEmailIsAlreadyRegistered() {
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null))
                .thenThrow(new DuplicateKeyException("dup"));

        final EmailAlreadyRegisteredException thrown = assertThrows(EmailAlreadyRegisteredException.class,
                () -> userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE, null));

        assertEquals(EMAIL, thrown.getEmail());
    }

    @Test
    void updateProfileThrowsWhenTheUserDoesNotExist() {
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.updateProfile(USER_ID, "New Name", null, LOCALE, User.DEFAULT_TIMEZONE));

        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    /**
     * imageService.store is stubbed on the exact bytes: under STRICT_STUBS an
     * unused stub fails the test, so the photo is stored before the row is
     * re-read; and the User returned is the re-read one.
     */
    @Test
    void updateProfilePhotoStoresThePhotoAndReturnsTheReloadedUser() {
        final byte[] photoBytes = {1, 2, 3};
        final User reloaded = new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now(), PHOTO_ID, null);
        when(imageService.store(photoBytes)).thenReturn(new Image(PHOTO_ID, photoBytes, ImageFormat.PNG));
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(reloaded));

        final User updated = userService.updateProfilePhoto(USER_ID, photoBytes);

        assertEquals(reloaded, updated);
        assertEquals(PHOTO_ID, updated.getProfileImageId());
    }

    @Test
    void updateProfilePhotoThrowsWhenTheUserDoesNotExist() {
        final byte[] photoBytes = {1, 2, 3};
        when(imageService.store(photoBytes)).thenReturn(new Image(PHOTO_ID, photoBytes, ImageFormat.PNG));
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.updateProfilePhoto(USER_ID, photoBytes));

        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    @Test
    void updateProfileWithPhotoAndLanguagesThrowsWhenTheUserDoesNotExist() {
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.updateProfile(USER_ID, NAME, null, LOCALE, User.DEFAULT_TIMEZONE, null,
                        null, List.of()));

        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    @Test
    void updateProfileRejectsARepeatedLanguage() {
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(persistedUser()));
        final List<StudentLanguage> repeated = List.of(
                new StudentLanguage(USER_ID, Language.EN, ProficiencyLevel.B2, null),
                new StudentLanguage(USER_ID, Language.EN, ProficiencyLevel.C1, null));

        final DuplicateStudentLanguageException thrown = assertThrows(DuplicateStudentLanguageException.class,
                () -> userService.updateProfile(USER_ID, NAME, null, LOCALE, User.DEFAULT_TIMEZONE, null,
                        null, repeated));

        assertEquals(Language.EN, thrown.getLanguage());
    }

    @Test
    void getLanguagesReturnsWhatTheDaoHoldsForThatStudent() {
        final List<StudentLanguage> languages = List.of(
                new StudentLanguage(USER_ID, Language.EN, ProficiencyLevel.B2, "Trabajo remoto"));
        when(studentLanguageDao.findByStudentId(USER_ID)).thenReturn(languages);

        final List<StudentLanguage> found = userService.getLanguages(USER_ID);

        assertEquals(languages, found);
    }

    @Test
    void changePasswordThrowsWhenTheCurrentPasswordDoesNotMatch() {
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(persistedUser()));
        when(passwordEncoder.matches("wrong-raw", HASHED_PASSWORD)).thenReturn(false);

        final IncorrectPasswordException thrown = assertThrows(IncorrectPasswordException.class,
                () -> userService.changePassword(USER_ID, "wrong-raw", "new-raw"));

        assertEquals(USER_ID, thrown.getUserId());
    }

    @Test
    void changePasswordThrowsWhenTheUserDoesNotExist() {
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> userService.changePassword(USER_ID, "current-raw", "new-raw"));

        assertEquals(USER_ID, thrown.getUserId().longValue());
    }
}
