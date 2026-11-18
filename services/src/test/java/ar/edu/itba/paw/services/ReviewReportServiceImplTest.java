package ar.edu.itba.paw.services;

import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReportedReviewDTO;
import ar.edu.itba.paw.model.dto.ReviewReportSummaryDTO;
import ar.edu.itba.paw.persistence.ReviewReportDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewReportServiceImplTest {

    private static final int PAGE = 2;
    private static final int PAGE_SIZE = 20;

    @Mock
    private ReviewReportDao reviewReportDao;

    @Mock
    private ReviewService reviewService;

    @InjectMocks
    private ReviewReportServiceImpl reviewReportService;

    private static Review review(final long id) {
        final Review review = mock(Review.class);
        when(review.getReviewId()).thenReturn(id);
        return review;
    }

    @Test
    void findReportedReviewsKeepsTheDaoOrder() {
        // Arrange
        final OffsetDateTime seven = OffsetDateTime.parse("2026-11-01T10:00:00Z");
        final OffsetDateTime three = OffsetDateTime.parse("2026-11-02T10:00:00Z");
        final Review review7 = review(7L);
        final Review review3 = review(3L);
        when(reviewReportDao.findReportedReviews(PAGE, PAGE_SIZE)).thenReturn(new PageDTO<>(
                List.of(new ReviewReportSummaryDTO(7L, 4, seven), new ReviewReportSummaryDTO(3L, 1, three)),
                PAGE, PAGE_SIZE, 22));
        when(reviewService.findByIds(List.of(7L, 3L))).thenReturn(List.of(review3, review7));

        // Act
        final PageDTO<ReportedReviewDTO> result = reviewReportService.findReportedReviews(PAGE, PAGE_SIZE);

        // Assert
        assertEquals(2, result.getItems().size());
        assertSame(review7, result.getItems().get(0).getReview());
        assertEquals(4, result.getItems().get(0).getReporterCount());
        assertEquals(seven, result.getItems().get(0).getLastReportedAt());
        assertSame(review3, result.getItems().get(1).getReview());
        assertEquals(1, result.getItems().get(1).getReporterCount());
        assertEquals(three, result.getItems().get(1).getLastReportedAt());
        assertEquals(PAGE, result.getPage());
        assertEquals(PAGE_SIZE, result.getPageSize());
        assertEquals(22, result.getTotalItems());
    }

    @Test
    void findReportedReviewsSkipsReviewsThatNoLongerExist() {
        // Arrange
        final Review review3 = review(3L);
        when(reviewReportDao.findReportedReviews(PAGE, PAGE_SIZE)).thenReturn(new PageDTO<>(
                List.of(new ReviewReportSummaryDTO(7L, 4, OffsetDateTime.now()),
                        new ReviewReportSummaryDTO(3L, 1, OffsetDateTime.now())),
                PAGE, PAGE_SIZE, 2));
        when(reviewService.findByIds(List.of(7L, 3L))).thenReturn(List.of(review3));

        // Act
        final PageDTO<ReportedReviewDTO> result = reviewReportService.findReportedReviews(PAGE, PAGE_SIZE);

        // Assert
        assertEquals(1, result.getItems().size());
        assertSame(review3, result.getItems().get(0).getReview());
    }

    @Test
    void findReportedReviewsReturnsAnEmptyPageWhenNothingIsReported() {
        // Arrange
        when(reviewReportDao.findReportedReviews(PAGE, PAGE_SIZE))
                .thenReturn(new PageDTO<>(List.of(), PAGE, PAGE_SIZE, 0));

        // Act
        final PageDTO<ReportedReviewDTO> result = reviewReportService.findReportedReviews(PAGE, PAGE_SIZE);

        // Assert
        assertTrue(result.getItems().isEmpty());
        assertEquals(0, result.getTotalItems());
    }
}
