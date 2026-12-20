package ar.edu.itba.paw.persistence;

import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class UserJpaDaoTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    @Autowired
    private UserJpaDao userDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    @Test
    void createReturnsTheNewUser() {
        // Arrange
        final String email = "new@test.com";

        // Act
        final User created = userDao.create(email, "Ana", "hashed-pw", AppLocale.ES, User.DEFAULT_TIMEZONE, null);

        // Assert
        assertEquals(email, created.getEmail());
    }

    @Test
    void createStoresThePassword() {
        // Arrange
        final String hashedPassword = "hashed-pw";

        // Act
        final User created = userDao.create("new@test.com", "Ana", hashedPassword, AppLocale.ES, User.DEFAULT_TIMEZONE, null);

        // Assert
        em.flush();
        final String storedPassword = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT password FROM users WHERE user_id = ?", String.class, created.getUserId());
        assertEquals(hashedPassword, storedPassword);
    }

    @Test
    void createReturnsTheGivenTimezone() {
        // Arrange
        final ZoneId signUpZone = MADRID;

        // Act
        final User created = userDao.create("madrid@test.com", "Ana", "hashed-pw", AppLocale.ES, signUpZone, null);

        // Assert
        assertEquals(signUpZone, created.getTimezone());
    }

    /** The zone a visitor signed up in is what the row gets, not the column default. */
    @Test
    void createStoresTheGivenTimezone() {
        // Arrange
        final ZoneId signUpZone = MADRID;

        // Act
        final User created = userDao.create("madrid@test.com", "Ana", "hashed-pw", AppLocale.ES, signUpZone, null);

        // Assert
        em.flush();
        final String storedTimezone = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT timezone FROM users WHERE user_id = ?", String.class, created.getUserId());
        assertEquals(signUpZone.getId(), storedTimezone);
    }

    /**
     * No em.flush() on purpose: the service assigns the new user's role in the
     * same transaction with a native INSERT into {@code user_roles}, which
     * references the users row, so that row has to exist before any flush.
     */
    @Test
    void createInsertsRowWithoutWaitingForFlush() {
        // Arrange
        final String email = "immediate@test.com";

        // Act
        final User created = userDao.create(email, "Ana", "hashed-pw", AppLocale.ES, User.DEFAULT_TIMEZONE, null);

        // Assert
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "users",
                "user_id = " + created.getUserId()));
    }

    /** The contract the service relies on to answer "try another email". */
    @Test
    void createWithARegisteredEmailThrowsDuplicateKeyException() {
        // Arrange
        final String email = "taken@test.com";
        insertUser(email);

        // Act
        assertThrows(DuplicateKeyException.class,
                () -> userDao.create(email, "Ana", "hashed-pw", AppLocale.ES, User.DEFAULT_TIMEZONE, null));

        // Assert
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "users",
                "email = '" + email + "'"));
    }

    @Test
    void findByEmailReturnsTheMatchingUser() {
        // Arrange
        final long id = insertUser("find@test.com");

        // Act
        final Optional<User> found = userDao.findByEmail("find@test.com");

        // Assert
        assertEquals(id, found.orElseThrow(AssertionError::new).getUserId());
    }

    @Test
    void findByEmailIsEmptyForAnUnknownEmail() {
        // Arrange
        final String unknownEmail = "nobody@test.com";

        // Act
        final Optional<User> found = userDao.findByEmail(unknownEmail);

        // Assert
        assertTrue(found.isEmpty());
    }

    @Test
    void findByIdMapsEveryColumn() {
        // Arrange
        final long imageId = insertImage();
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, password, description, locale, timezone, profile_image_id, "
                + "native_language_code) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                "full@test.com", "Ana", "hash", "Bio", "en", "Europe/Madrid", imageId, "fr");
        final long id = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, "full@test.com");

        // Act
        final Optional<User> found = userDao.findById(id);

        // Assert
        final User user = found.orElseThrow(AssertionError::new);
        assertEquals("full@test.com", user.getEmail());
        assertEquals("Ana", user.getName());
        assertEquals("hash", user.getPassword());
        assertEquals("Bio", user.getDescription());
        assertEquals(AppLocale.EN, user.getLocale());
        assertEquals(MADRID, user.getTimezone());
        assertEquals(imageId, user.getProfileImageId());
        assertEquals(Language.FR, user.getNativeLanguage());
    }

    /** Every teachable language survives the round trip through its stored code. */
    @ParameterizedTest
    @EnumSource(Language.class)
    void findByIdMapsEveryNativeLanguageCode(final Language language) {
        // Arrange
        final long id = insertUser("native@test.com");
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE users SET native_language_code = ? WHERE user_id = ?", language.getCode(), id);

        // Act
        final Optional<User> found = userDao.findById(id);

        // Assert
        assertEquals(language, found.orElseThrow(AssertionError::new).getNativeLanguage());
    }

    /** Every site locale survives the round trip through its stored code. */
    @ParameterizedTest
    @EnumSource(AppLocale.class)
    void findByIdMapsEveryLocaleCode(final AppLocale locale) {
        // Arrange
        final long id = insertUser("locale@test.com");
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE users SET locale = ? WHERE user_id = ?", locale.getCode(), id);

        // Act
        final Optional<User> found = userDao.findById(id);

        // Assert
        assertEquals(locale, found.orElseThrow(AssertionError::new).getLocale());
    }

    @Test
    void findByIdMapsMissingPhotoAndNativeLanguageAsNull() {
        // Arrange
        final long id = insertUser("plain@test.com");

        // Act
        final Optional<User> found = userDao.findById(id);

        // Assert
        final User user = found.orElseThrow(AssertionError::new);
        assertNull(user.getProfileImageId());
        assertNull(user.getNativeLanguage());
    }

    @Test
    void updateChangesNameLocaleAndTimezone() {
        // Arrange
        final long id = insertUser("update@test.com");
        final User user = em.find(User.class, id);

        // Act
        userDao.update(user, "New Name", AppLocale.EN, MADRID, null, null);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT name, locale, timezone FROM users WHERE user_id = ?", id);
        assertEquals("New Name", row.get("name"));
        assertEquals("en", row.get("locale"));
        assertEquals("Europe/Madrid", row.get("timezone"));
    }

    @Test
    void updateChangesProfileImageIdAndNativeLanguage() {
        // Arrange
        final long id = insertUser("photo@test.com");
        final long imageId = insertImage();
        final User user = em.find(User.class, id);
        final Image image = em.find(Image.class, imageId);

        // Act
        userDao.update(user, "New Name", AppLocale.ES, User.DEFAULT_TIMEZONE, image, Language.FR);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT profile_image_id, native_language_code FROM users WHERE user_id = ?", id);
        assertEquals(imageId, ((Number) row.get("profile_image_id")).longValue());
        assertEquals("fr", row.get("native_language_code"));
    }

    @Test
    void updateProfileImageReplacesOnlyThePhoto() {
        // Arrange
        final long id = insertUser("newphoto@test.com");
        final long oldImageId = insertImage();
        final long newImageId = insertImage();
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE users SET profile_image_id = ?, name = ?, native_language_code = ? WHERE user_id = ?",
                oldImageId, "Keep Me", "fr", id);
        final User user = em.find(User.class, id);
        final Image newImage = em.find(Image.class, newImageId);

        // Act
        userDao.updateProfileImage(user, newImage);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT profile_image_id, name, native_language_code FROM users WHERE user_id = ?", id);
        assertEquals(newImageId, ((Number) row.get("profile_image_id")).longValue());
        assertEquals("Keep Me", row.get("name"));
        assertEquals("fr", row.get("native_language_code"));
    }

    @Test
    void updateDoesNotTouchThePassword() {
        // Arrange
        final long id = insertUser("keeppass@test.com");
        jdbcTemplate.getJdbcOperations().update("UPDATE users SET password = ? WHERE user_id = ?", "original-hash", id);
        final User user = em.find(User.class, id);

        // Act
        userDao.update(user, "New Name", AppLocale.ES, User.DEFAULT_TIMEZONE, null, null);

        // Assert
        em.flush();
        final String password = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT password FROM users WHERE user_id = ?", String.class, id);
        assertEquals("original-hash", password);
    }

    @Test
    void updatePasswordChangesOnlyThePassword() {
        // Arrange
        final long id = insertUser("changepass@test.com");
        final User user = em.find(User.class, id);

        // Act
        userDao.updatePassword(user, "new-hashed-pw");

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT password, name FROM users WHERE user_id = ?", id);
        assertEquals("new-hashed-pw", row.get("password"));
        assertEquals("Original Name", row.get("name"));
    }

    /** Each switch lands in its own column: a pair of crossed booleans would fail one of the cases. */
    @ParameterizedTest
    @CsvSource({
            "false, true, true, true",
            "true, false, true, true",
            "true, true, false, true",
            "true, true, true, false"
    })
    void updateNotificationPreferencesStoresEachSwitchInItsColumn(final boolean reservations,
            final boolean cancellations, final boolean reminders, final boolean reviews) {
        // Arrange
        final long id = insertUser("prefs@test.com");
        final User user = em.find(User.class, id);

        // Act
        userDao.updateNotificationPreferences(user,
                new NotificationPreferences(reservations, cancellations, reminders, reviews));

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT notify_reservations, notify_cancellations, notify_reminders, notify_reviews "
                + "FROM users WHERE user_id = ?", id);
        assertEquals(reservations, row.get("notify_reservations"));
        assertEquals(cancellations, row.get("notify_cancellations"));
        assertEquals(reminders, row.get("notify_reminders"));
        assertEquals(reviews, row.get("notify_reviews"));
    }

    @Test
    void createStartsWithEveryNotificationEnabled() {
        // Arrange (nothing: the account is new)

        // Act
        final User created = userDao.create("new@test.com", "Ana", "hashed-pw", AppLocale.ES,
                User.DEFAULT_TIMEZONE, null);

        // Assert
        em.flush();
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "users",
                "user_id = " + created.getUserId() + " AND notify_reservations AND notify_cancellations"
                + " AND notify_reminders AND notify_reviews"));
    }

    @Test
    void enableSetsTheEnabledFlag() {
        // Arrange
        final long id = insertUser("enable@test.com");
        final User user = em.find(User.class, id);

        // Act
        userDao.enable(user);

        // Assert
        em.flush();
        final boolean enabled = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT enabled FROM users WHERE user_id = ?", Boolean.class, id);
        assertTrue(enabled);
    }

    @Test
    void findLanguagesIsEmptyForAUserWithNoLanguages() {
        // Arrange
        final long id = insertUser("student@test.com");

        // Act
        final List<StudentLanguage> languages = userDao.findLanguages(id);

        // Assert
        assertTrue(languages.isEmpty());
    }

    @Test
    void findLanguagesMapsLanguageLevelAndGoal() {
        // Arrange
        final long id = insertUser("student@test.com");
        insertLanguage(id, "en", "B2", "Trabajo remoto");

        // Act
        final List<StudentLanguage> languages = userDao.findLanguages(id);

        // Assert
        assertEquals(1, languages.size());
        assertEquals(id, languages.get(0).getStudentId());
        assertEquals(Language.EN, languages.get(0).getLanguage());
        assertEquals(ProficiencyLevel.B2, languages.get(0).getLevel());
        assertEquals("Trabajo remoto", languages.get(0).getGoal());
    }

    @Test
    void replaceLanguagesInsertsEveryLanguageGiven() {
        // Arrange
        final long id = insertUser("student@test.com");
        final User user = em.find(User.class, id);
        final List<StudentLanguage> languages = List.of(
                new StudentLanguage(Language.EN, ProficiencyLevel.B2, "Trabajo remoto"),
                new StudentLanguage(Language.FR, ProficiencyLevel.A1, null));

        // Act
        userDao.replaceLanguages(user, languages);

        // Assert
        final List<Map<String, Object>> rows = storedLanguages(id);
        assertEquals(2, rows.size());
        assertEquals("en", rows.get(0).get("language_code"));
        assertEquals("B2", rows.get(0).get("level"));
        assertEquals("Trabajo remoto", rows.get(0).get("goal"));
        assertEquals("fr", rows.get(1).get("language_code"));
        assertNull(rows.get(1).get("goal"));
    }

    @Test
    void replaceLanguagesDropsLanguagesNoLongerInTheList() {
        // Arrange
        final long id = insertUser("student@test.com");
        insertLanguage(id, "en", "B2", null);
        insertLanguage(id, "fr", "A1", null);
        final User user = em.find(User.class, id);

        // Act
        userDao.replaceLanguages(user, List.of(
                new StudentLanguage(Language.DE, ProficiencyLevel.C1, "Mudarme a Berlin")));

        // Assert
        final List<Map<String, Object>> rows = storedLanguages(id);
        assertEquals(1, rows.size());
        assertEquals("de", rows.get(0).get("language_code"));
        assertEquals("C1", rows.get(0).get("level"));
        assertEquals("Mudarme a Berlin", rows.get(0).get("goal"));
    }

    @Test
    void replaceLanguagesWithAnEmptyListClearsEveryLanguage() {
        // Arrange
        final long id = insertUser("student@test.com");
        insertLanguage(id, "en", "B2", null);
        final User user = em.find(User.class, id);

        // Act
        userDao.replaceLanguages(user, List.of());

        // Assert
        assertTrue(storedLanguages(id).isEmpty());
    }

    @Test
    void replaceLanguagesUpdatesExistingLanguageLevelAndGoal() {
        // Arrange
        final long id = insertUser("student@test.com");
        insertLanguage(id, "en", "B2", "Old goal");
        final User user = em.find(User.class, id);

        // Act
        userDao.replaceLanguages(user, List.of(
                new StudentLanguage(Language.EN, ProficiencyLevel.C1, "New goal")));

        // Assert
        final List<Map<String, Object>> rows = storedLanguages(id);
        assertEquals(1, rows.size());
        assertEquals("en", rows.get(0).get("language_code"));
        assertEquals("C1", rows.get(0).get("level"));
        assertEquals("New goal", rows.get(0).get("goal"));
    }

    @Test
    void replaceLanguagesNeverTouchesAnotherUsersLanguages() {
        // Arrange
        final long id = insertUser("student@test.com");
        final long otherId = insertUser("other@test.com");
        insertLanguage(otherId, "it", "A2", null);
        final User user = em.find(User.class, id);

        // Act
        userDao.replaceLanguages(user, List.of(
                new StudentLanguage(Language.EN, ProficiencyLevel.B2, null)));

        // Assert
        final List<Map<String, Object>> otherRows = storedLanguages(otherId);
        assertEquals(1, otherRows.size());
        assertEquals("it", otherRows.get(0).get("language_code"));
    }

    @Test
    void findByIdsReturnsTheRequestedUsers() {
        // Arrange
        final long firstId = insertUser("first@test.com");
        final long secondId = insertUser("second@test.com");
        insertUser("third@test.com");

        // Act
        final List<User> users = userDao.findByIds(List.of(firstId, secondId));

        // Assert
        assertEquals(Set.of("first@test.com", "second@test.com"),
                users.stream().map(User::getEmail).collect(Collectors.toSet()));
    }

    @Test
    void findByIdsReturnsEmptyForEmptyInput() {
        // Arrange
        insertUser("first@test.com");

        // Act
        final List<User> users = userDao.findByIds(List.of());

        // Assert
        assertTrue(users.isEmpty());
    }

    @Test
    void findByEmailLoadsMappedRoles() {
        // Arrange
        final long id = insertUser("roles@test.com");
        insertRole(id, Role.STUDENT);
        insertRole(id, Role.ADMIN);

        // Act
        final Optional<User> found = userDao.findByEmail("roles@test.com");

        // Assert
        assertEquals(Set.of(Role.STUDENT, Role.ADMIN), found.orElseThrow(AssertionError::new).getRoles());
    }

    @Test
    void findByIdLoadsMappedRoles() {
        // Arrange
        final long id = insertUser("roles-id@test.com");
        insertRole(id, Role.TUTOR);

        // Act
        final Optional<User> found = userDao.findById(id);

        // Assert
        assertEquals(Set.of(Role.TUTOR), found.orElseThrow(AssertionError::new).getRoles());
    }

    private void insertRole(final long ownerId, final Role role) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO user_roles (user_id, role_id) SELECT ?, role_id FROM roles WHERE role_name = ?",
                ownerId, role.authority());
    }

    private long insertUser(final String email) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, "Original Name", "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private long insertImage() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO images (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                "image/png", 3, new byte[] {1, 2, 3});
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(image_id) FROM images", Long.class);
    }

    private void insertLanguage(final long ownerId, final String languageCode, final String level,
                                final String goal) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO student_languages (student_id, language_code, level, goal) VALUES (?, ?, ?, ?)",
                ownerId, languageCode, level, goal);
    }

    private List<Map<String, Object>> storedLanguages(final long ownerId) {
        return jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT language_code, level, goal FROM student_languages WHERE student_id = ? ORDER BY language_code",
                ownerId);
    }
}
