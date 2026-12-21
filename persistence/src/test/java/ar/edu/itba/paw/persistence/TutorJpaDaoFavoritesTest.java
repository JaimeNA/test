package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The favorites of {@link TutorJpaDao}. Setup and verification go through raw
 * SQL, and every test makes exactly one call to the DAO.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class TutorJpaDaoFavoritesTest {

    private static final OffsetDateTime JANUARY = OffsetDateTime.of(2026, 1, 1, 10, 0, 0, 0, ZoneOffset.UTC);
    private static final OffsetDateTime FEBRUARY = OffsetDateTime.of(2026, 2, 1, 10, 0, 0, 0, ZoneOffset.UTC);

    @Autowired
    private TutorJpaDao tutorDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    // ---- addFavorite -----------------------------------------------------

    @Test
    void addFavoriteStoresThePair() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long tutorId = insertTutor("tutor@example.com", true, JANUARY);

        // Act
        final boolean added = tutorDao.addFavorite(user(studentId), tutor(tutorId));

        // Assert
        assertTrue(added);
        assertEquals(1, favoriteRows(studentId, tutorId));
    }

    @Test
    void addFavoriteOfAnAlreadyFavoriteTutorLeavesASingleRow() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long tutorId = insertTutor("tutor@example.com", true, JANUARY);
        insertFavorite(studentId, tutorId);

        // Act
        final boolean added = tutorDao.addFavorite(user(studentId), tutor(tutorId));

        // Assert
        assertFalse(added);
        assertEquals(1, favoriteRows(studentId, tutorId));
    }

    // ---- removeFavorite --------------------------------------------------

    @Test
    void removeFavoriteDeletesOnlyThatPair() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long tutorId = insertTutor("tutor@example.com", true, JANUARY);
        final long otherTutorId = insertTutor("other@example.com", true, FEBRUARY);
        insertFavorite(studentId, tutorId);
        insertFavorite(studentId, otherTutorId);

        // Act
        tutorDao.removeFavorite(user(studentId), tutor(tutorId));

        // Assert
        assertEquals(0, favoriteRows(studentId, tutorId));
        assertEquals(1, favoriteRows(studentId, otherTutorId));
    }

    @Test
    void removeFavoriteOfATutorThatWasNotFavoriteChangesNothing() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long tutorId = insertTutor("tutor@example.com", true, JANUARY);
        final long otherTutorId = insertTutor("other@example.com", true, FEBRUARY);
        insertFavorite(studentId, otherTutorId);

        // Act
        tutorDao.removeFavorite(user(studentId), tutor(tutorId));

        // Assert
        assertEquals(1, favoriteRows(studentId, otherTutorId));
    }

    // ---- isFavorite ------------------------------------------------------

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void isFavoriteReflectsTheStoredPair(final boolean stored) {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long tutorId = insertTutor("tutor@example.com", true, JANUARY);
        if (stored) {
            insertFavorite(studentId, tutorId);
        }

        // Act
        final boolean favorite = tutorDao.isFavorite(user(studentId), tutor(tutorId));

        // Assert
        assertEquals(stored, favorite);
    }

    // ---- search / count --------------------------------------------------

    @Test
    void searchByFavoritesReturnsOnlyThatStudentsFavorites() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long otherStudentId = insertUser("other-student@example.com");
        final long favoriteId = insertTutor("favorite@example.com", true, JANUARY);
        insertTutor("plain@example.com", true, FEBRUARY);
        final long othersFavoriteId = insertTutor("others@example.com", true, FEBRUARY);
        insertFavorite(studentId, favoriteId);
        insertFavorite(otherStudentId, othersFavoriteId);

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria(studentId).build());

        // Assert
        assertEquals(Collections.singletonList(favoriteId), idsOf(found));
    }

    @Test
    void countByFavoritesCountsOnlyThatStudentsFavorites() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long favoriteId = insertTutor("favorite@example.com", true, JANUARY);
        insertTutor("plain@example.com", true, FEBRUARY);
        insertFavorite(studentId, favoriteId);

        // Act
        final int count = tutorDao.count(criteria(studentId).build());

        // Assert
        assertEquals(1, count);
    }

    @Test
    void searchByFavoritesPaginatesWithoutRepeatingATutor() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long newerId = insertTutor("newer@example.com", true, FEBRUARY);
        final long olderId = insertTutor("older@example.com", true, JANUARY);
        insertFavorite(studentId, newerId);
        insertFavorite(studentId, olderId);

        // Act
        final PageDTO<TutorMatchDTO> secondPage = tutorDao.search(criteria(studentId).page(2).pageSize(1).build());

        // Assert
        assertEquals(Collections.singletonList(olderId), idsOf(secondPage));
    }

    @Test
    void searchByFavoritesCombinesWithTheOtherFiltersAsAnd() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long englishId = insertTutor("english@example.com", true, JANUARY);
        final long germanId = insertTutor("german@example.com", true, FEBRUARY);
        jdbcTemplate.getJdbcOperations().update("UPDATE tutor_languages SET language_code = 'de' WHERE tutor_id = ?",
                germanId);
        insertFavorite(studentId, englishId);
        insertFavorite(studentId, germanId);

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(
                criteria(studentId).language(Language.EN).build());

        // Assert
        assertEquals(Collections.singletonList(englishId), idsOf(found));
    }

    @Test
    void searchByFavoritesOmitsAnUnpublishedTutor() {
        // Arrange
        final long studentId = insertUser("student@example.com");
        final long publishedId = insertTutor("published@example.com", true, JANUARY);
        final long hiddenId = insertTutor("hidden@example.com", false, FEBRUARY);
        insertFavorite(studentId, publishedId);
        insertFavorite(studentId, hiddenId);

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria(studentId).build());

        // Assert
        assertEquals(Collections.singletonList(publishedId), idsOf(found));
    }

    // ---- helpers ---------------------------------------------------------

    private static TutorSearchCriteriaDTO.Builder criteria(final long studentId) {
        return TutorSearchCriteriaDTO.builder().favoritedByUserId(studentId);
    }

    private static List<Long> idsOf(final PageDTO<TutorMatchDTO> tutors) {
        return tutors.getItems().stream().map(match -> match.getTutor().getId()).collect(Collectors.toList());
    }

    private static User user(final long id) {
        return new User(id, "u" + id + "@example.com", null, "User " + id, null, AppLocale.ES, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now(), true);
    }

    private static Tutor tutor(final long id) {
        return Tutor.builder(id).user(user(id)).minutesPerClass((short) 60).modalities(EnumSet.of(Modality.VIRTUAL))
                .createdAt(OffsetDateTime.now()).build();
    }

    private int favoriteRows(final long studentId, final long tutorId) {
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM favorite_tutors WHERE student_id = ? AND tutor_id = ?", Integer.class,
                studentId, tutorId);
    }

    private void insertFavorite(final long studentId, final long tutorId) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO favorite_tutors (student_id, tutor_id) VALUES (?, ?)", studentId, tutorId);
    }

    private long insertUser(final String email) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, email, "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    /** A tutor teaching English, created at the given instant (the default order is newest first). */
    private long insertTutor(final String email, final boolean published, final OffsetDateTime createdAt) {
        final long id = insertUser(email);
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, presentation, published, minutes_per_class, created_at) "
                        + "VALUES (?, ?, ?, ?, ?)",
                id, "Presentation of " + email, published, 60, Timestamp.from(createdAt.toInstant()));
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_modalities (tutor_id, modality) VALUES (?, ?)", id, Modality.VIRTUAL.name());
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                id, "en", "A1", "C2", new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY);
        return id;
    }
}
