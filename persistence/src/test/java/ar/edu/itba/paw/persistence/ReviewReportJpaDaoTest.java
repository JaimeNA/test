package ar.edu.itba.paw.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ReviewReport;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Tutor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class ReviewReportJpaDaoTest {

    private static final String TUTOR_EMAIL = "tutor@test.com";
    private static final String USER_EMAIL = "user@test.com";
    private static final String TUTOR_NAME = "tutor";
    private static final String USER_NAME = "user";
    private static final String REVIEW_COMMENT = "My review";
    private static final int REVIEW_RATING = 2;

    @Autowired
    private ReviewReportJpaDao reviewReportDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    private Tutor tutor;
    private User student;
    private Review review;

    @BeforeEach
    void insertReview() {
        final long tutorId = insertUser(TUTOR_EMAIL, TUTOR_NAME);
        insertTutorProfile(tutorId);

        final long studentId = insertUser(USER_EMAIL, USER_NAME);

        final long reviewId = insertReview(tutorId, studentId, REVIEW_RATING, REVIEW_COMMENT);

        tutor = em.find(Tutor.class, tutorId);
        student = em.find(User.class, studentId);
        review = em.find(Review.class, reviewId);
    }

    @Test
    void createReviewReport() {
        // Arrange

        // Act
        reviewReportDao.create(review.getReviewId(), student.getUserId());

        // Assert
        em.flush();
        assertEquals(1, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM review_reports WHERE reporter_user_id = ? AND review_id = ?",
                Integer.class, student.getUserId(), review.getReviewId()));
    }

    @Test
    void findAllReturnsAllReports() {
        // Arrange
        final long otherUserId = insertUser("other@test.com", "other");
        insertReviewReport(review.getReviewId(), student.getUserId());
        insertReviewReport(review.getReviewId(), otherUserId);

        // Act
        final PageDTO<ReviewReport> page = reviewReportDao.findAll(1, 10);

        // Assert
        assertEquals(2, page.getItems().size());
        assertEquals(2, page.getTotalItems());
    }

    @Test
    void findByReporterUserIdReturnsOnlyThatUsersReports() {
        // Arrange
        final long otherUserId = insertUser("other@test.com", "other");
        insertReviewReport(review.getReviewId(), student.getUserId());
        insertReviewReport(review.getReviewId(), otherUserId);

        // Act
        final PageDTO<ReviewReport> page =
                reviewReportDao.findByReporterUserId(student.getUserId(), 1, 10);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals(1, page.getTotalItems());
    }

    @Test
    void reportByUserExistsReturnsTrueWhenReported() {
        // Arrange
        insertReviewReport(review.getReviewId(), student.getUserId());

        // Act
        final boolean exists = reviewReportDao.reportByUserExists(review.getReviewId(), student.getUserId());

        // Assert
        assertTrue(exists);
    }

    @Test
    void deleteByReviewIdRemovesAllReportsOfThatReview() {
        // Arrange
        final long otherUserId = insertUser("other@test.com", "other");
        insertReviewReport(review.getReviewId(), student.getUserId());
        insertReviewReport(review.getReviewId(), otherUserId);

        // Act
        reviewReportDao.deleteByReviewId(review.getReviewId());

        // Assert
        em.flush();
        assertEquals(0, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM review_reports WHERE review_id = ?",
                Integer.class, review.getReviewId()));
    }

    @Test
    void deleteByReporterUserIdRemovesOnlyThatUsersReports() {
        // Arrange
        final long otherUserId = insertUser("other@test.com", "other");
        insertReviewReport(review.getReviewId(), student.getUserId());
        insertReviewReport(review.getReviewId(), otherUserId);

        // Act
        reviewReportDao.deleteByReporterUserId(student.getUserId());

        // Assert
        em.flush();
        assertEquals(0, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM review_reports WHERE reporter_user_id = ?",
                Integer.class, student.getUserId()));
        assertEquals(1, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM review_reports WHERE reporter_user_id = ?",
                Integer.class, otherUserId));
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

    private void insertReviewReport(final long reviewId, final long reporterUserId) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO review_reports (review_id, reporter_user_id) VALUES (?, ?)",
                reviewId, reporterUserId);
    }

    private long insertReview(final long forTutorId, final long forStudentId, final int rating, final String comment) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reviews (tutor_id, student_id, rating, comment) VALUES (?, ?, ?, ?)",
                forTutorId, forStudentId, rating, comment);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT review_id FROM reviews WHERE student_id = ?", Long.class, forStudentId);
    }

}
