package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.RecurringReservationWithCounterpart;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.RecurringReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.persistence.RecurringReservationDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class RecurringReservationServiceImplTest {

    private static final long TUTOR_ID = 1L;
    private static final long STUDENT_ID = 2L;
    private static final short TUESDAY = 1; // 0=Mon, 1=Tue
    private static final LocalTime TIME_START = LocalTime.of(10, 0);
    private static final LocalTime TIME_END = LocalTime.of(11, 0);
    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Mock
    private RecurringReservationDao recurringReservationDao;

    @Mock
    private TutorService tutorService;

    @Mock
    private UserService userService;

    @Mock
    private ReservationService reservationService;

    @InjectMocks
    private RecurringReservationServiceImpl recurringReservationService;

    private Tutor mockTutor;

    @BeforeEach
    void setUp() {
        mockTutor = Tutor.builder(TUTOR_ID)
                .published(true)
                .user(new User(TUTOR_ID, "tutor@test.com", "hash", "Tutor Test", null, "es", ZONE, OffsetDateTime.now(), true))
                .languages(Collections.singletonList(new TutorLanguage(
                        10L, TUTOR_ID, Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2,
                        new BigDecimal("5000"), "ARS")))
                .availability(Arrays.asList(
                        new WeeklyTimeRange((short) 1, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                        new WeeklyTimeRange((short) 2, LocalTime.of(14, 0), LocalTime.of(18, 0))))
                .build();
    }

    @Test
    void bookRecurringClassSuccess() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        when(recurringReservationDao.countPendingByTutorAndStudent(TUTOR_ID, STUDENT_ID)).thenReturn(0);
        when(recurringReservationDao.hasOverlappingReservation(TUTOR_ID, TUESDAY, TIME_START, TIME_END)).thenReturn(false);

        final LocalDate firstClassDate = LocalDate.now().plusDays(2);
        final RecurringReservation created = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                firstClassDate,
                ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        when(recurringReservationDao.create(anyLong(), anyLong(), any(), anyShort(), any(), any(), any(), any(), anyString()))
                .thenReturn(created);

        // Act
        final RecurringReservation result = recurringReservationService.bookRecurringClass(
                TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END);

        // Assert
        assertNotNull(result);
        assertEquals(100L, result.getRecurringReservationId());
    }

    @Test
    void bookRecurringClassSelfBookingThrowsException() {
        // Arrange: student and tutor have the same id

        // Act & Assert
        assertThrows(ReservationSelfBookingException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, TUTOR_ID, Language.EN, TUESDAY, TIME_START, TIME_END));
    }

    @Test
    void bookRecurringClassLanguageNotOfferedThrowsException() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);

        // Act & Assert
        assertThrows(TutorLanguageNotOfferedException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, STUDENT_ID, Language.DE, TUESDAY, TIME_START, TIME_END));
    }

    @Test
    void bookRecurringClassOutsideAvailabilityThrowsException() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);

        // Act & Assert
        assertThrows(ReservationOutsideAvailabilityException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, STUDENT_ID, Language.EN, (short) 4, TIME_START, TIME_END));
    }

    @Test
    void bookRecurringClassTooManyPendingThrowsException() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        when(recurringReservationDao.countPendingByTutorAndStudent(TUTOR_ID, STUDENT_ID)).thenReturn(3);

        // Act & Assert
        assertThrows(ReservationTooManyPendingRequestsException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END));
    }

    @Test
    void bookRecurringClassOverlappingRecurringThrowsConflict() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        when(recurringReservationDao.countPendingByTutorAndStudent(TUTOR_ID, STUDENT_ID)).thenReturn(0);
        when(recurringReservationDao.hasOverlappingReservation(TUTOR_ID, TUESDAY, TIME_START, TIME_END)).thenReturn(true);

        // Act & Assert
        assertThrows(ReservationConflictException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END));
    }

    @Test
    void calculateNextFreeClassDateImmediateWhenNoSingleConflict() {
        // Arrange
        when(reservationService.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(false);

        // Act
        final LocalDate result = recurringReservationService.calculateNextFreeClassDate(
                TUTOR_ID, TUESDAY, TIME_START, TIME_END, ZONE);

        // Assert
        final LocalDate expectedNextTuesday = LocalDate.now(ZONE).plusDays(1)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.TUESDAY));
        assertEquals(expectedNextTuesday, result);
    }

    @Test
    void calculateNextFreeClassDateDeferredWhenSingleConflict() {
        // Arrange
        when(reservationService.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(true);

        // Act
        final LocalDate result = recurringReservationService.calculateNextFreeClassDate(
                TUTOR_ID, TUESDAY, TIME_START, TIME_END, ZONE);

        // Assert
        final LocalDate expectedNextTuesday = LocalDate.now(ZONE).plusDays(1)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.TUESDAY));
        final LocalDate expectedDeferredTuesday = expectedNextTuesday.plusWeeks(1);
        assertEquals(expectedDeferredTuesday, result);
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        // Arrange
        when(recurringReservationDao.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(RecurringReservationNotFoundException.class, () ->
                recurringReservationService.getById(999L));
    }

    @Test
    void getRecurringBookedGridMarksRecurringReservationsUnconditionally() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);

        final LocalDate deferredFirstClass = LocalDate.of(2026, 10, 27);
        final RecurringReservation r = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                deferredFirstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        when(recurringReservationDao.findActiveByTutorId(TUTOR_ID))
                .thenReturn(Collections.singletonList(r));

        final LocalDate week1Start = LocalDate.of(2026, 10, 15);

        // Act
        final ar.edu.itba.paw.model.WeeklyGrid grid = recurringReservationService.getRecurringBookedGrid(
                TUTOR_ID, ZONE, week1Start);

        // Assert
        assertTrue(grid.getCells()[TUESDAY][20], "Recurring calendar must mark active recurring class as busy unconditionally");
    }

    @Test
    void getEffectiveRecurringBookedGridDoesNotMarkDatesBeforeFirstClassDate() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);

        final LocalDate deferredFirstClass = LocalDate.of(2026, 10, 27);
        final RecurringReservation r = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                deferredFirstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        when(recurringReservationDao.findActiveByTutorId(TUTOR_ID))
                .thenReturn(Collections.singletonList(r));

        final LocalDate week1Start = LocalDate.of(2026, 10, 15);

        // Act
        final ar.edu.itba.paw.model.WeeklyGrid grid1 = recurringReservationService.getEffectiveRecurringBookedGrid(
                TUTOR_ID, ZONE, week1Start);

        // Assert
        assertFalse(grid1.getCells()[TUESDAY][20], "Day 20 must NOT be marked in single mode since recurring class starts on Day 27");
    }

    @Test
    void getEffectiveRecurringBookedGridMarksDatesOnOrAfterFirstClassDate() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);

        final LocalDate deferredFirstClass = LocalDate.of(2026, 10, 27);
        final RecurringReservation r = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                deferredFirstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        when(recurringReservationDao.findActiveByTutorId(TUTOR_ID))
                .thenReturn(Collections.singletonList(r));

        final LocalDate week2Start = LocalDate.of(2026, 10, 22);

        // Act
        final ar.edu.itba.paw.model.WeeklyGrid grid2 = recurringReservationService.getEffectiveRecurringBookedGrid(
                TUTOR_ID, ZONE, week2Start);

        // Assert
        assertTrue(grid2.getCells()[TUESDAY][20], "Day 27 MUST be marked as busy since recurring class starts on Day 27");
    }

    @Test
    void confirmReservationWhenPendingChangesStateToConfirmed() {
        // Arrange
        final RecurringReservation pending = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        final RecurringReservation confirmed = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(pending), Optional.of(confirmed));
        when(recurringReservationDao.confirm(100L)).thenReturn(1);

        // Act
        final RecurringReservation result = recurringReservationService.confirmReservation(100L);

        // Assert
        assertEquals(ReservationState.CONFIRMED, result.getState());
    }

    @Test
    void confirmReservationWhenDaoReturnsZeroThrowsNotFound() {
        // Arrange
        final RecurringReservation pending = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(pending));
        when(recurringReservationDao.confirm(100L)).thenReturn(0);

        // Act & Assert
        assertThrows(RecurringReservationNotFoundException.class, () ->
                recurringReservationService.confirmReservation(100L));
    }

    @Test
    void cancelByStudentDeletesReservationAndReturnsIt() {
        // Arrange
        final RecurringReservation r = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(r));

        // Act
        final RecurringReservation result = recurringReservationService.cancelByStudent(100L);

        // Assert
        assertEquals(100L, result.getRecurringReservationId());
    }

    @Test
    void cancelByTutorDeletesReservationAndReturnsIt() {
        // Arrange
        final RecurringReservation r = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(r));

        // Act
        final RecurringReservation result = recurringReservationService.cancelByTutor(100L);

        // Assert
        assertEquals(100L, result.getRecurringReservationId());
    }

    @Test
    void getByStudentIdWithTutorNameReturnsPageWithCount() {
        // Arrange
        when(recurringReservationDao.countByStudentId(STUDENT_ID)).thenReturn(1);
        final RecurringReservation r = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        final RecurringReservationWithCounterpart item = new RecurringReservationWithCounterpart(
                r, "Tutor Name", "tutor@test.com");
        when(recurringReservationDao.findByStudentIdWithTutorName(STUDENT_ID, 1, 10))
                .thenReturn(Collections.singletonList(item));

        // Act
        final PageDTO<RecurringReservationWithCounterpart> page =
                recurringReservationService.getByStudentIdWithTutorName(STUDENT_ID, 1, 10);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals(1, page.getTotalItems());
    }

    @Test
    void getByTutorIdWithStudentNameReturnsPageWithCount() {
        // Arrange
        when(recurringReservationDao.countByTutorId(TUTOR_ID)).thenReturn(1);
        final RecurringReservation r = new RecurringReservation(
                100L, TUTOR_ID, STUDENT_ID, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
        final RecurringReservationWithCounterpart item = new RecurringReservationWithCounterpart(
                r, "Student Name", "student@test.com");
        when(recurringReservationDao.findByTutorIdWithStudentName(TUTOR_ID, 1, 10))
                .thenReturn(Collections.singletonList(item));

        // Act
        final PageDTO<RecurringReservationWithCounterpart> page =
                recurringReservationService.getByTutorIdWithStudentName(TUTOR_ID, 1, 10);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals(1, page.getTotalItems());
    }
}
