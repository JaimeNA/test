package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.dto.RatingSummaryDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class ReviewJpaDaoTest {

    @Autowired
    private ReviewJpaDao reviewDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    private long tutorId;
    private long studentId;

    @BeforeEach
    void insertParticipants() {
        tutorId = insertUser("tutor@example.com", "Bruno Diaz");
        studentId = insertUser("student@example.com", "Ana Perez");
        insertTutorProfile(tutorId);
    }

    @Test
    void createInsertsAReviewReadableAsARow() {
        // Arrange: tutor and student from @BeforeEach, no review between them yet

        // Act
        reviewDao.create(tutorId, studentId, 4, "Muy buena tutora.");

        // Assert
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT tutor_id, student_id, rating, comment FROM reviews WHERE tutor_id = ? AND student_id = ?",
                tutorId, studentId);
        assertEquals(tutorId, ((Number) row.get("tutor_id")).longValue());
        assertEquals(studentId, ((Number) row.get("student_id")).longValue());
        assertEquals(4, ((Number) row.get("rating")).intValue());
        assertEquals("Muy buena tutora.", row.get("comment"));
    }

    /** The one positive-path test of the JOIN against users: the author's name has to come from the read, not be assumed. */
    @Test
    void findByTutorAndStudentMapsEveryColumnIncludingTheAuthorName() {
        // Arrange
        insertReview(tutorId, studentId, 4, "Muy buena tutora.");

        // Act
        final Optional<Review> found =
                reviewDao.findByTutorAndStudent(tutorId, studentId);

        // Assert
        final Review review = found.orElseThrow(AssertionError::new);

        assertNotNull(review.getTutor());
        assertNotNull(review.getStudent());
        assertEquals(tutorId, review.getTutor().getId());
        assertEquals(studentId, review.getStudent().getUserId());
        assertEquals("Ana Perez", review.getStudent().getName());
        assertEquals(4, review.getRating());
        assertEquals("Muy buena tutora.", review.getComment());
    }

    @Test
    void findByTutorAndStudentIsEmptyWhenThereIsNoReview() {
        // Arrange: tutor and student from @BeforeEach, no review between them

        // Act
        final Optional<Review> found = reviewDao.findByTutorAndStudent(tutorId, studentId);

        // Assert
        assertTrue(found.isEmpty());
    }

    @Test
    void updateChangesRatingAndComment() {
        // Arrange
        insertReview(tutorId, studentId, 2, "Meh.");
        final long reviewId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT review_id FROM reviews WHERE tutor_id = ? AND student_id = ?", Long.class, tutorId, studentId);
        final Review review = em.find(Review.class, reviewId);

        // Act
        reviewDao.update(review, 5, "Mejoró mucho.");

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT rating, comment FROM reviews WHERE tutor_id = ? AND student_id = ?", tutorId, studentId);
        assertEquals(5, ((Number) row.get("rating")).intValue());
        assertEquals("Mejoró mucho.", row.get("comment"));
    }

    /** The contract ReviewServiceImpl.saveReview relies on to turn a concurrent duplicate submission into ReviewAlreadyExistsException. */
    @Test
    void createTwiceForTheSamePairThrowsDuplicateKeyException() {
        // Arrange
        insertReview(tutorId, studentId, 3, null);

        // Act
        assertThrows(DuplicateKeyException.class,
                () -> reviewDao.create(tutorId, studentId, 4, "Otra vez"));

        // Assert
        final int stored = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT rating FROM reviews WHERE tutor_id = ? AND student_id = ?", Integer.class, tutorId, studentId);
        assertEquals(3, stored);
    }

    @Test
    void findByTutorPaginatesNewestEditFirst() {
        // Arrange
        final long otherStudentId = insertUser("other@example.com", "Otro Alumno");
        insertReviewAt(tutorId, studentId, 3, "Primera", "2026-01-01T00:00:00Z");
        insertReviewAt(tutorId, otherStudentId, 5, "Segunda", "2026-02-01T00:00:00Z");

        // Act
        final PageDTO<Review> firstPage = reviewDao.findByTutor(tutorId, 1, 1);

        // Assert
        assertEquals(1, firstPage.getItems().size());
        assertEquals("Segunda", firstPage.getItems().get(0).getComment());
        assertEquals(2, firstPage.getTotalItems());
    }

    /** Two reviews tied on updated_at must break the tie by id, or a page can skip or repeat a row. */
    @Test
    void findByTutorBreaksUpdatedAtTiesByIdDescending() {
        // Arrange
        final long otherStudentId = insertUser("other@example.com", "Otro Alumno");
        insertReviewAt(tutorId, studentId, 3, "Primera", "2026-01-01T00:00:00Z");
        insertReviewAt(tutorId, otherStudentId, 5, "Segunda", "2026-01-01T00:00:00Z");
        final long lowerId = reviewIdFor(tutorId, studentId);
        final long higherId = reviewIdFor(tutorId, otherStudentId);

        // Act
        final PageDTO<Review> page2 = reviewDao.findByTutor(tutorId, 2, 1);

        // Assert
        assertTrue(higherId > lowerId);
        assertEquals(1, page2.getItems().size());
        assertEquals(lowerId, page2.getItems().get(0).getReviewId());
    }

    @Test
    void countByTutorCountsOnlyThatTutorsReviews() {
        // Arrange
        final long otherTutorId = insertUser("other-tutor@example.com", "Otro Tutor");
        insertTutorProfile(otherTutorId);
        insertReview(otherTutorId, studentId, 5, null);
        insertReview(tutorId, studentId, 4, null);

        // Act
        final int count = reviewDao.countByTutor(tutorId);

        // Assert
        assertEquals(1, count);
    }

    @Test
    void getSummariesAveragesAndCountsPerTutorSkippingTutorsWithNone() {
        // Arrange
        final long otherTutorId = insertUser("other-tutor@example.com", "Otro Tutor");
        insertTutorProfile(otherTutorId);
        final long secondStudentId = insertUser("second-student@example.com", "Otro Alumno");
        insertReview(tutorId, studentId, 4, null);
        insertReview(tutorId, secondStudentId, 5, null);
        final long untouchedTutorId = insertUser("untouched-tutor@example.com", "Sin Reseñas");
        insertTutorProfile(untouchedTutorId);

        // Act
        final Map<Long, RatingSummaryDTO> summaries = reviewDao.getSummaries(
                List.of(tutorId, otherTutorId, untouchedTutorId));

        // Assert
        // 4 and 5 average to a fractional 4.5: proves AVG isn't silently
        // truncated to an integer on HSQLDB (see SELECT_SUMMARIES's CAST).
        assertEquals(0, new BigDecimal("4.5").compareTo(summaries.get(tutorId).getAverage()));
        assertEquals(2, summaries.get(tutorId).getCount());
        assertTrue(summaries.get(otherTutorId) == null || summaries.get(otherTutorId).isEmpty());
        assertTrue(!summaries.containsKey(untouchedTutorId));
    }

    @Test
    void getSummariesWithAnEmptyListReturnsAnEmptyMap() {
        // Arrange
        final List<Long> noTutors = List.of();

        // Act
        final Map<Long, RatingSummaryDTO> summaries = reviewDao.getSummaries(noTutors);

        // Assert
        assertTrue(summaries.isEmpty());
    }

    @Test
    void deleteReview() {
        // Arrange
        insertReview(tutorId, studentId, 4, null);
        final long reviewId = reviewIdFor(tutorId, studentId);

        // Act
        final boolean deleted = reviewDao.delete(reviewId);

        // Assert
        em.flush();
        assertTrue(deleted);
        assertEquals(0, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM reviews WHERE review_id = ?", Integer.class, reviewId));
    }

    @Test
    void findByTutorNotReportedByUserExcludesReviewsReportedByThatUser() {
        // Arrange
        final long otherStudentId = insertUser("other@example.com", "Otro Alumno");
        final long reporterId = insertUser("reporter@example.com", "Reportero");
        insertReviewAt(tutorId, studentId, 3, "Reportada", "2026-01-01T00:00:00Z");
        insertReviewAt(tutorId, otherStudentId, 5, "Visible", "2026-02-01T00:00:00Z");
        insertReviewReport(reviewIdFor(tutorId, studentId), reporterId);

        // Act
        final PageDTO<Review> page = reviewDao.findByTutorNotReportedByUser(tutorId, reporterId, 1, 10);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals("Visible", page.getItems().get(0).getComment());
        assertEquals(1, page.getTotalItems());
    }

    @Test
    void findByTutorNotReportedByUserKeepsReviewsReportedByOtherUsers() {
        // Arrange
        final long otherStudentId = insertUser("other@example.com", "Otro Alumno");
        final long reporterId = insertUser("reporter@example.com", "Reportero");
        final long otherReporterId = insertUser("other-reporter@example.com", "Otro Reportero");
        insertReviewAt(tutorId, studentId, 3, "Primera", "2026-01-01T00:00:00Z");
        insertReviewAt(tutorId, otherStudentId, 5, "Segunda", "2026-02-01T00:00:00Z");
        insertReviewReport(reviewIdFor(tutorId, studentId), otherReporterId);

        // Act
        final PageDTO<Review> page = reviewDao.findByTutorNotReportedByUser(tutorId, reporterId, 1, 10);

        // Assert
        assertEquals(2, page.getItems().size());
        assertEquals(2, page.getTotalItems());
    }

    @Test
    void findByIdsReturnsTheRequestedReviewsWithStudentAndTutorUser() {
        // Arrange
        final long studentB = insertUser("b@example.com", "Beto");
        final long studentC = insertUser("c@example.com", "Carla");
        insertReview(tutorId, studentId, 4, "A");
        insertReview(tutorId, studentB, 3, "B");
        insertReview(tutorId, studentC, 2, "C");
        final long reviewA = reviewIdFor(tutorId, studentId);
        final long reviewB = reviewIdFor(tutorId, studentB);
        em.flush();
        em.clear();

        // Act
        final List<Review> found = reviewDao.findByIds(List.of(reviewA, reviewB));

        // Assert
        assertEquals(2, found.size());
        final Review a = found.stream().filter(r -> r.getReviewId() == reviewA).findFirst().orElseThrow(AssertionError::new);
        assertEquals("Ana Perez", a.getStudent().getName());
        assertEquals("Bruno Diaz", a.getTutor().getUser().getName());
    }

    @Test
    void findByIdsReturnsEmptyForEmptyInput() {
        // Arrange
        insertReview(tutorId, studentId, 4, "A");

        // Act
        final List<Review> found = reviewDao.findByIds(List.of());

        // Assert
        assertTrue(found.isEmpty());
    }

    // --- fixture helpers (raw SQL only) ---

    private long insertUser(final String email, final String name) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, name, "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private void insertTutorProfile(final long id) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, published, minutes_per_class) VALUES (?, TRUE, 60)", id);
    }

    private void insertReview(final long forTutorId, final long forStudentId, final int rating, final String comment) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reviews (tutor_id, student_id, rating, comment) VALUES (?, ?, ?, ?)",
                forTutorId, forStudentId, rating, comment);
    }
    
    private void insertReviewReport(final long reviewId, final long reporterUserId) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO review_reports (review_id, reporter_user_id) VALUES (?, ?)",
                reviewId, reporterUserId);
    }

    private void insertReviewAt(final long forTutorId, final long forStudentId, final int rating,
                                final String comment, final String updatedAtIso) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reviews (tutor_id, student_id, rating, comment, updated_at) VALUES (?, ?, ?, ?, ?)",
                forTutorId, forStudentId, rating, comment, java.sql.Timestamp.from(java.time.Instant.parse(updatedAtIso)));
    }

    private long reviewIdFor(final long forTutorId, final long forStudentId) {
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT review_id FROM reviews WHERE tutor_id = ? AND student_id = ?",
                Long.class, forTutorId, forStudentId);
    }
}
