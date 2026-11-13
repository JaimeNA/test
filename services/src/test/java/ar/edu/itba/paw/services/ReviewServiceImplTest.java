package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.RatingSummaryDTO;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException;
import ar.edu.itba.paw.model.exceptions.ReviewNotFoundException;
import ar.edu.itba.paw.persistence.ReviewDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    private static final long TUTOR_ID = 7L;
    private static final long STUDENT_ID = 21L;
    private static final long REVIEW_ID = 100L;

    @Mock
    private ReviewDao reviewDao;

    @Mock
    private ReservationService reservationService;

    @Mock
    private UserService userService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private static Review review(final int rating) {
        return new Review(
            REVIEW_ID,
            mock(Tutor.class),
            mock(User.class),
            "Ana Perez",
            rating,
            "Comentario",
            OffsetDateTime.now(),
            OffsetDateTime.now()
        );
    }
    
    /**
     * reviewDao is never stubbed here: the eligibility check runs before any
     * DAO call, so if the implementation regressed and skipped it, the
     * unstubbed dao would return Optional.empty()/null defaults and the
     * assertion on the exception type — not on any dao interaction — would
     * be the thing that fails.
     */
    @Test
    void saveReviewThrowsWhenTheStudentNeverHadACompletedClassWithTheTutor() {
        // Arrange
        when(reservationService.hasCompletedClassWith(STUDENT_ID, TUTOR_ID)).thenReturn(false);

        // Act
        final ReviewNotAllowedException thrown = assertThrows(ReviewNotAllowedException.class,
                () -> reviewService.saveReview(STUDENT_ID, TUTOR_ID, 4, "Buena clase"));

        // Assert
        assertEquals(STUDENT_ID, thrown.getStudentId());
        assertEquals(TUTOR_ID, thrown.getTutorId());
    }

    @Test
    void saveReviewTranslatesADuplicateKeyRaceIntoADomainException() {
        // Arrange
        when(reservationService.hasCompletedClassWith(STUDENT_ID, TUTOR_ID)).thenReturn(true);
        when(reviewDao.findByTutorAndStudent(TUTOR_ID, STUDENT_ID)).thenReturn(Optional.empty());
        doThrow(new DuplicateKeyException("duplicate")).when(reviewDao).create(TUTOR_ID, STUDENT_ID, 4, "Buena clase");

        // Act
        final ReviewAlreadyExistsException thrown = assertThrows(ReviewAlreadyExistsException.class,
                () -> reviewService.saveReview(STUDENT_ID, TUTOR_ID, 4, "Buena clase"));

        // Assert
        assertEquals(TUTOR_ID, thrown.getTutorId());
        assertEquals(STUDENT_ID, thrown.getStudentId());
    }

    @Test
    void findOwnReviewReturnsWhatTheDaoHasForThatPair() {
        // Arrange
        final Review review = review(4);
        when(reviewDao.findByTutorAndStudent(TUTOR_ID, STUDENT_ID)).thenReturn(Optional.of(review));

        // Act
        final Optional<Review> found = reviewService.findOwnReview(STUDENT_ID, TUTOR_ID);

        // Assert
        assertEquals(Optional.of(review), found);
    }

    @Test
    void getSummaryReturnsEmptyForATutorWithNoReviews() {
        // Arrange
        when(reviewDao.getSummaries(eq(List.of(TUTOR_ID)))).thenReturn(Map.of());

        // Act
        final RatingSummaryDTO summary = reviewService.getSummary(TUTOR_ID);

        // Assert
        assertEquals(RatingSummaryDTO.EMPTY, summary);
    }

    @Test
    void getSummaryReturnsWhatTheDaoComputedForThatTutor() {
        // Arrange
        final RatingSummaryDTO summary = new RatingSummaryDTO(new BigDecimal("4.5"), 8);
        when(reviewDao.getSummaries(eq(List.of(TUTOR_ID)))).thenReturn(Map.of(TUTOR_ID, summary));

        // Act
        final RatingSummaryDTO found = reviewService.getSummary(TUTOR_ID);

        // Assert
        assertEquals(summary, found);
    }

    @Test
    void getByIdReturnsTheReview() {
        // Arrange
        final Review review = review(5);
        when(reviewDao.findById(REVIEW_ID)).thenReturn(Optional.of(review));

        // Act
        final Review found = reviewService.getById(REVIEW_ID);

        // Assert
        assertSame(review, found);
    }

    @Test
    void getByIdThrowsWhenReviewDoesNotExist() {
        // Arrange
        when(reviewDao.findById(REVIEW_ID)).thenReturn(Optional.empty());

        // Act
        final ReviewNotFoundException thrown =
                assertThrows(ReviewNotFoundException.class, () -> reviewService.getById(REVIEW_ID));

        // Assert
        assertEquals(REVIEW_ID, thrown.getReviewId());
    }

    @Test
    void deleteReviewThrowsWhenTheReviewWasAlreadyDeleted() {
        // Arrange
        final Review review = review(5);
        when(reviewDao.delete(REVIEW_ID)).thenReturn(false);

        // Act
        final ReviewNotFoundException thrown =
                assertThrows(ReviewNotFoundException.class, () -> reviewService.deleteReview(review));

        // Assert
        assertEquals(REVIEW_ID, thrown.getReviewId());
    }
}
