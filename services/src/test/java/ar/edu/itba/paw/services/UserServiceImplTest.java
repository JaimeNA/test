package ar.edu.itba.paw.services;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageFormat;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.persistence.RoleDao;
import ar.edu.itba.paw.persistence.StudentLanguageDao;
import ar.edu.itba.paw.persistence.UserDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final long USER_ID = 1L;
    private static final String EMAIL = "student@mail.com";
    private static final String NAME = "Ana";
    private static final String RAW_PASSWORD = "Str0ngPass!";
    private static final String HASHED_PASSWORD = "hashed";
    private static final String LOCALE = "es";

    /** Same fake-over-mock choice as RoleServiceImplTest: real state, no verify(). */
    private static final class InMemoryRoleDao implements RoleDao {
        private final Map<Long, List<String>> rolesByUser = new HashMap<>();

        @Override
        public List<String> findByUser(final long userId) {
            return new ArrayList<>(rolesByUser.getOrDefault(userId, List.of()));
        }

        @Override
        public void assign(final long userId, final String roleName) {
            rolesByUser.computeIfAbsent(userId, k -> new ArrayList<>()).add(roleName);
        }
    }

    /** In-memory fake: lets updateProfile/changePassword tests read back real state. */
    private static final class InMemoryUserDao implements UserDao {
        private final Map<Long, User> usersById = new HashMap<>();
        private final Map<Long, String> passwordsById = new HashMap<>();

        void seed(final User user) {
            usersById.put(user.getUserId(), user);
            passwordsById.put(user.getUserId(), user.getPassword());
        }

        @Override
        public User create(final String email, final String name, final String password, final String locale,
                           final ZoneId timezone) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Optional<User> findByEmail(final String email) {
            return usersById.values().stream().filter(u -> u.getEmail().equals(email)).findFirst();
        }

        @Override
        public Optional<User> findById(final long id) {
            return Optional.ofNullable(usersById.get(id))
                    .map(u -> new User(u.getUserId(), u.getEmail(), passwordsById.get(id), u.getName(),
                            u.getDescription(), u.getLocale(), u.getTimezone(), u.getCreatedAt(),
                            u.getProfileImageId(), u.getNativeLanguage()));
        }

        @Override
        public void update(final long userId, final String name, final String description, final String locale,
                            final ZoneId timezone, final Long profileImageId, final String nativeLanguageCode) {
            final User current = usersById.get(userId);
            final Language nativeLanguage = nativeLanguageCode == null ? null : Language.fromCode(nativeLanguageCode);
            usersById.put(userId, new User(current.getUserId(), current.getEmail(), current.getPassword(),
                    name, description, locale, timezone, current.getCreatedAt(), profileImageId, nativeLanguage));
        }

        @Override
        public void updatePassword(final long userId, final String passwordHash) {
            passwordsById.put(userId, passwordHash);
        }
    }

    /** Same fake-over-mock choice as the DAOs above: real state, no verify(). */
    private static final class InMemoryStudentLanguageDao implements StudentLanguageDao {
        private final Map<Long, List<StudentLanguage>> byStudent = new HashMap<>();

        @Override
        public List<StudentLanguage> findByStudentId(final long studentId) {
            return new ArrayList<>(byStudent.getOrDefault(studentId, List.of()));
        }

        @Override
        public void replaceAll(final long studentId, final List<StudentLanguage> languages) {
            byStudent.put(studentId, new ArrayList<>(languages));
        }
    }

    @Mock
    private UserDao userDao;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    @Mock
    private ImageService imageService;

    private RoleService roleService;
    private InMemoryStudentLanguageDao studentLanguageDao;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        roleService = new RoleServiceImpl(new InMemoryRoleDao());
        studentLanguageDao = new InMemoryStudentLanguageDao();
        userService = new UserServiceImpl(userDao, passwordEncoder, emailService, roleService, imageService,
                studentLanguageDao);
    }

    private User persistedUser() {
        return new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now());
    }

    @Test
    void createGrantsRoleStudentToTheNewUser() {
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE)).thenReturn(persistedUser());

        final User created = userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE);

        assertTrue(roleService.findByUser(created.getUserId()).contains(Role.STUDENT));
    }

    /** The account is created in the zone the visitor signed up in, not in the default. */
    @Test
    void createKeepsTheZoneTheVisitorSignedUpIn() {
        final ZoneId madrid = ZoneId.of("Europe/Madrid");
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, madrid)).thenReturn(
                new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, madrid, OffsetDateTime.now()));

        final User created = userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, madrid);

        assertEquals(madrid, created.getTimezone());
    }

    @Test
    void createStillThrowsOnDuplicateEmailAndGrantsNoRole() {
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE)).thenThrow(new DuplicateKeyException("dup"));

        assertThrows(EmailAlreadyRegisteredException.class,
                () -> userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE, User.DEFAULT_TIMEZONE));
        assertEquals(List.of(), roleService.findByUser(USER_ID));
    }

    private UserServiceImpl serviceWithFakeDao(final InMemoryUserDao fakeDao) {
        return new UserServiceImpl(fakeDao, passwordEncoder, emailService, roleService, imageService,
                studentLanguageDao);
    }

    @Test
    void updateProfileChangesTheEditableFields() {
        final InMemoryUserDao fakeDao = new InMemoryUserDao();
        fakeDao.seed(persistedUser());
        final UserServiceImpl service = serviceWithFakeDao(fakeDao);

        service.updateProfile(USER_ID, "New Name", "New bio", "en", ZoneId.of("Europe/Madrid"));

        final User updated = fakeDao.findById(USER_ID).orElseThrow(AssertionError::new);
        assertEquals("New Name", updated.getName());
        assertEquals("New bio", updated.getDescription());
        assertEquals("en", updated.getLocale());
        assertEquals(ZoneId.of("Europe/Madrid"), updated.getTimezone());
    }

    @Test
    void updateProfileThrowsWhenTheUserDoesNotExist() {
        final UserServiceImpl service = serviceWithFakeDao(new InMemoryUserDao());

        assertThrows(UserNotFoundException.class,
                () -> service.updateProfile(USER_ID, "New Name", null, "es", User.DEFAULT_TIMEZONE));
    }

    @Test
    void getLanguagesReturnsWhatStudentLanguageDaoHasForThatStudent() {
        studentLanguageDao.replaceAll(USER_ID, List.of(
                new StudentLanguage(USER_ID, Language.EN, ProficiencyLevel.B2, "Trabajo remoto")));
        final UserServiceImpl service = serviceWithFakeDao(new InMemoryUserDao());

        final List<StudentLanguage> languages = service.getLanguages(USER_ID);

        assertEquals(1, languages.size());
        assertEquals(Language.EN, languages.get(0).getLanguage());
    }

    @Test
    void updateProfileWithNoNewPhotoKeepsTheExistingOne() {
        final InMemoryUserDao fakeDao = new InMemoryUserDao();
        fakeDao.seed(new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE,
                User.DEFAULT_TIMEZONE, OffsetDateTime.now(), 7L, null));
        final UserServiceImpl service = serviceWithFakeDao(fakeDao);

        service.updateProfile(USER_ID, "New Name", null, "en", ZoneId.of("Europe/Madrid"), null, null, List.of());

        final User updated = fakeDao.findById(USER_ID).orElseThrow(AssertionError::new);
        assertEquals(7L, updated.getProfileImageId());
    }

    @Test
    void updateProfileWithANewPhotoStoresItAndUsesTheNewId() {
        final InMemoryUserDao fakeDao = new InMemoryUserDao();
        fakeDao.seed(persistedUser());
        final UserServiceImpl service = serviceWithFakeDao(fakeDao);
        final byte[] photoBytes = {1, 2, 3};
        when(imageService.store(photoBytes)).thenReturn(new Image(99L, photoBytes, ImageFormat.PNG));

        service.updateProfile(USER_ID, NAME, null, LOCALE, User.DEFAULT_TIMEZONE, photoBytes, null,
                List.of());

        final User updated = fakeDao.findById(USER_ID).orElseThrow(AssertionError::new);
        assertEquals(99L, updated.getProfileImageId());
    }

    @Test
    void updateProfileSetsTheNativeLanguageAndReplacesTheLearningLanguages() {
        final InMemoryUserDao fakeDao = new InMemoryUserDao();
        fakeDao.seed(persistedUser());
        final UserServiceImpl service = serviceWithFakeDao(fakeDao);

        service.updateProfile(USER_ID, NAME, null, LOCALE, User.DEFAULT_TIMEZONE, null, Language.PT,
                List.of(new StudentLanguage(USER_ID, Language.EN, ProficiencyLevel.B2, "Trabajo remoto")));

        final User updated = fakeDao.findById(USER_ID).orElseThrow(AssertionError::new);
        assertEquals(Language.PT, updated.getNativeLanguage());
        assertEquals(1, studentLanguageDao.findByStudentId(USER_ID).size());
        assertEquals(Language.EN, studentLanguageDao.findByStudentId(USER_ID).get(0).getLanguage());
    }

    @Test
    void updateProfileRejectsARepeatedLanguage() {
        final InMemoryUserDao fakeDao = new InMemoryUserDao();
        fakeDao.seed(persistedUser());
        final UserServiceImpl service = serviceWithFakeDao(fakeDao);
        final List<StudentLanguage> repeated = List.of(
                new StudentLanguage(USER_ID, Language.EN, ProficiencyLevel.B2, null),
                new StudentLanguage(USER_ID, Language.EN, ProficiencyLevel.C1, null));

        assertThrows(DuplicateStudentLanguageException.class,
                () -> service.updateProfile(USER_ID, NAME, null, LOCALE, User.DEFAULT_TIMEZONE, null,
                        null, repeated));
        assertTrue(studentLanguageDao.findByStudentId(USER_ID).isEmpty());
    }

    @Test
    void theFiveArgOverloadPreservesPhotoNativeLanguageAndLearningLanguages() {
        final InMemoryUserDao fakeDao = new InMemoryUserDao();
        fakeDao.seed(new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE,
                User.DEFAULT_TIMEZONE, OffsetDateTime.now(), 7L, Language.PT));
        studentLanguageDao.replaceAll(USER_ID, List.of(new StudentLanguage(USER_ID, Language.EN,
                ProficiencyLevel.B2, "Trabajo remoto")));
        final UserServiceImpl service = serviceWithFakeDao(fakeDao);

        service.updateProfile(USER_ID, "New Name", null, "es", User.DEFAULT_TIMEZONE);

        final User updated = fakeDao.findById(USER_ID).orElseThrow(AssertionError::new);
        assertEquals(7L, updated.getProfileImageId());
        assertEquals(Language.PT, updated.getNativeLanguage());
        assertEquals(1, studentLanguageDao.findByStudentId(USER_ID).size());
    }

    @Test
    void changePasswordReHashesTheNewPasswordWhenCurrentMatches() {
        final InMemoryUserDao fakeDao = new InMemoryUserDao();
        fakeDao.seed(persistedUser());
        final UserServiceImpl service = serviceWithFakeDao(fakeDao);
        when(passwordEncoder.matches("current-raw", HASHED_PASSWORD)).thenReturn(true);
        when(passwordEncoder.encode("new-raw")).thenReturn("new-hashed");

        service.changePassword(USER_ID, "current-raw", "new-raw");

        assertEquals("new-hashed", fakeDao.findById(USER_ID).orElseThrow(AssertionError::new).getPassword());
    }

    @Test
    void changePasswordThrowsAndDoesNotChangeAnythingWhenCurrentDoesNotMatch() {
        final InMemoryUserDao fakeDao = new InMemoryUserDao();
        fakeDao.seed(persistedUser());
        final UserServiceImpl service = serviceWithFakeDao(fakeDao);
        when(passwordEncoder.matches("wrong-raw", HASHED_PASSWORD)).thenReturn(false);

        assertThrows(IncorrectPasswordException.class,
                () -> service.changePassword(USER_ID, "wrong-raw", "new-raw"));
        assertEquals(HASHED_PASSWORD, fakeDao.findById(USER_ID).orElseThrow(AssertionError::new).getPassword());
    }

    @Test
    void changePasswordThrowsWhenTheUserDoesNotExist() {
        final UserServiceImpl service = serviceWithFakeDao(new InMemoryUserDao());

        assertThrows(UserNotFoundException.class,
                () -> service.changePassword(USER_ID, "current-raw", "new-raw"));
    }
}
