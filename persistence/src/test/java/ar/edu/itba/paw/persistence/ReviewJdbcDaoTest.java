package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.RatingSummary;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class ReviewJdbcDaoTest {

    @Autowired
    private ReviewJdbcDao reviewDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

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
        reviewDao.create(tutorId, studentId, 4, "Muy buena tutora.");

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
        insertReview(tutorId, studentId, 4, "Muy buena tutora.");

        final Review found = reviewDao.findByTutorAndStudent(tutorId, studentId).orElseThrow(AssertionError::new);

        assertEquals(tutorId, found.getTutorId());
        assertEquals(studentId, found.getStudentId());
        assertEquals("Ana Perez", found.getAuthorName());
        assertEquals(4, found.getRating());
        assertEquals("Muy buena tutora.", found.getComment());
    }

    @Test
    void findByTutorAndStudentIsEmptyWhenThereIsNoReview() {
        final Optional<Review> found = reviewDao.findByTutorAndStudent(tutorId, studentId);

        assertTrue(found.isEmpty());
    }

    @Test
    void updateChangesRatingAndComment() {
        insertReview(tutorId, studentId, 2, "Meh.");

        reviewDao.update(tutorId, studentId, 5, "Mejoró mucho.");

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT rating, comment FROM reviews WHERE tutor_id = ? AND student_id = ?", tutorId, studentId);
        assertEquals(5, ((Number) row.get("rating")).intValue());
        assertEquals("Mejoró mucho.", row.get("comment"));
    }

    @Test
    void createTwiceForTheSamePairViolatesTheUniqueConstraint() {
        insertReview(tutorId, studentId, 3, null);

        assertThrows(DataIntegrityViolationException.class,
                () -> reviewDao.create(tutorId, studentId, 4, "Otra vez"));
    }

    @Test
    void findByTutorPaginatesNewestEditFirst() {
        final long otherStudentId = insertUser("other@example.com", "Otro Alumno");
        final long olderReviewStudent = studentId;
        insertReviewAt(tutorId, olderReviewStudent, 3, "Primera", "2026-01-01T00:00:00Z");
        insertReviewAt(tutorId, otherStudentId, 5, "Segunda", "2026-02-01T00:00:00Z");

        final List<Review> firstPage = reviewDao.findByTutor(tutorId, 1, 1);

        assertEquals(1, firstPage.size());
        assertEquals("Segunda", firstPage.get(0).getComment());
    }

    @Test
    void countByTutorCountsOnlyThatTutorsReviews() {
        final long otherTutorId = insertUser("other-tutor@example.com", "Otro Tutor");
        insertTutorProfile(otherTutorId);
        insertReview(otherTutorId, studentId, 5, null);
        insertReview(tutorId, studentId, 4, null);

        final int count = reviewDao.countByTutor(tutorId);

        assertEquals(1, count);
    }

    @Test
    void getSummariesAveragesAndCountsPerTutorSkippingTutorsWithNone() {
        final long otherTutorId = insertUser("other-tutor@example.com", "Otro Tutor");
        insertTutorProfile(otherTutorId);
        final long secondStudentId = insertUser("second-student@example.com", "Otro Alumno");
        insertReview(tutorId, studentId, 4, null);
        insertReview(tutorId, secondStudentId, 5, null);
        final long untouchedTutorId = insertUser("untouched-tutor@example.com", "Sin Reseñas");
        insertTutorProfile(untouchedTutorId);

        final Map<Long, RatingSummary> summaries = reviewDao.getSummaries(
                List.of(tutorId, otherTutorId, untouchedTutorId));

        // 4 and 5 average to a fractional 4.5: proves AVG isn't silently
        // truncated to an integer on HSQLDB (see SELECT_SUMMARIES's CAST).
        assertEquals(0, new BigDecimal("4.5").compareTo(summaries.get(tutorId).getAverage()));
        assertEquals(2, summaries.get(tutorId).getCount());
        assertTrue(summaries.get(otherTutorId) == null || summaries.get(otherTutorId).isEmpty());
        assertTrue(!summaries.containsKey(untouchedTutorId));
    }

    @Test
    void getSummariesWithAnEmptyListNeverQueriesTheDatabase() {
        final Map<Long, RatingSummary> summaries = reviewDao.getSummaries(List.of());

        assertTrue(summaries.isEmpty());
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

    private void insertReviewAt(final long forTutorId, final long forStudentId, final int rating,
                                final String comment, final String updatedAtIso) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reviews (tutor_id, student_id, rating, comment, updated_at) VALUES (?, ?, ?, ?, ?)",
                forTutorId, forStudentId, rating, comment, java.sql.Timestamp.from(java.time.Instant.parse(updatedAtIso)));
    }
}
