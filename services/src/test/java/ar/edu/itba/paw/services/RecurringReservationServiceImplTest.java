package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.dto.CalendarMonthDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReservationUpdateDTO;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.ReservationRejection;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.InvalidReservationTransitionException;
import ar.edu.itba.paw.model.exceptions.RecurringReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.ReservationTooLongException;
import ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.persistence.RecurringReservationDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class RecurringReservationServiceImplTest {

    private static final long TUTOR_ID = 1L;
    private static final long STUDENT_ID = 2L;
    private static final String STUDENT_EMAIL = "ana@mail.com";
    private static final String STUDENT_NAME = "Ana Pérez";
    private static final short TUESDAY = 1; // 0=Mon, 1=Tue
    private static final LocalTime TIME_START = LocalTime.of(10, 0);
    private static final LocalTime TIME_END = LocalTime.of(11, 0);
    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final LocalDate A_TUESDAY = LocalDate.of(2026, 10, 27);
    private static final OffsetDateTime TIME_START_INSTANT =
            ZonedDateTime.of(A_TUESDAY, TIME_START, ZONE).toOffsetDateTime();
    private static final OffsetDateTime TIME_END_INSTANT =
            ZonedDateTime.of(A_TUESDAY, TIME_END, ZONE).toOffsetDateTime();
    private static final LocalTime TIME_START_UTC =
            TIME_START_INSTANT.atZoneSameInstant(ZoneOffset.UTC).toLocalTime();
    private static final LocalTime TIME_END_UTC =
            TIME_END_INSTANT.atZoneSameInstant(ZoneOffset.UTC).toLocalTime();
    private static final short TUESDAY_UTC =
            (short) (TIME_START_INSTANT.atZoneSameInstant(ZoneOffset.UTC).getDayOfWeek().getValue() - 1);
    private static final LocalDate A_FRIDAY = LocalDate.of(2026, 10, 30);
    private static final OffsetDateTime FRIDAY_START_INSTANT =
            ZonedDateTime.of(A_FRIDAY, TIME_START, ZONE).toOffsetDateTime();
    private static final OffsetDateTime FRIDAY_END_INSTANT =
            ZonedDateTime.of(A_FRIDAY, TIME_END, ZONE).toOffsetDateTime();

    @Mock
    private RecurringReservationDao recurringReservationDao;

    @Mock
    private UserService userService;

    @Mock
    private TutorService tutorService;

    @Mock
    private ReservationService reservationService;

    @Mock
    private EmailService emailService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private RecurringReservationServiceImpl recurringReservationService;

    private Tutor mockTutor;
    private User mockStudent;

    @BeforeEach
    void setUp() {
        mockTutor = Tutor.builder(TUTOR_ID)
                .published(true)
                .user(new User(TUTOR_ID, "tutor@test.com", "hash", "Tutor Test", null, AppLocale.ES, ZONE, OffsetDateTime.now(), true))
                .languages(Collections.singletonList(new TutorLanguage(
                        10L, TUTOR_ID, Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2,
                        new BigDecimal("5000"), "ARS")))
                .availability(Arrays.asList(
                        new WeeklyTimeRange((short) 1, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                        new WeeklyTimeRange((short) 2, LocalTime.of(14, 0), LocalTime.of(18, 0))))
                .build();
		mockStudent = new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, AppLocale.ES, ZONE,
                OffsetDateTime.now(), true);
    }

    @Test
    void bookRecurringClassSuccess() {
        // Arrange
        when(recurringReservationDao.countPendingByTutorAndStudent(any(Tutor.class), any(User.class))).thenReturn(0);
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        when(recurringReservationDao.hasOverlappingReservation(mockTutor, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC)).thenReturn(false);

        final LocalDate firstClassDate = LocalDate.now().plusDays(2);
        final RecurringReservation created = new RecurringReservation(100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDate,
                ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.create(any(), any(), any(), anyShort(), any(), any(), any(), any(), anyString()))
                .thenReturn(created);

        // Act
        final RecurringReservation result = recurringReservationService.bookRecurringClass(
                TUTOR_ID, mockStudent, Language.EN, TIME_START_INSTANT, TIME_END_INSTANT);

        // Assert
        assertNotNull(result);
        assertEquals(100L, result.getRecurringReservationId());
    }

    @Test
    void bookingTheSameBlockWrittenInTheStudentsOwnZoneSucceeds() {
        // Arrange: student in Madrid books slot that corresponds to Tuesday 10:00-11:00 in Buenos Aires
        when(recurringReservationDao.countPendingByTutorAndStudent(any(Tutor.class), any(User.class))).thenReturn(0);
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        when(recurringReservationDao.hasOverlappingReservation(mockTutor, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC)).thenReturn(false);

        final LocalDate firstClassDate = LocalDate.now().plusDays(2);
        final RecurringReservation created = new RecurringReservation(100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDate,
                ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.create(any(), any(), any(), anyShort(), any(), any(), any(), any(), anyString()))
                .thenReturn(created);

        final OffsetDateTime startInMadrid = TIME_START_INSTANT.atZoneSameInstant(MADRID).toOffsetDateTime();
        final OffsetDateTime endInMadrid = TIME_END_INSTANT.atZoneSameInstant(MADRID).toOffsetDateTime();

        // Act
        final RecurringReservation result = recurringReservationService.bookRecurringClass(
                TUTOR_ID, mockStudent, Language.EN, startInMadrid, endInMadrid);

        // Assert
        assertNotNull(result);
        assertEquals(100L, result.getRecurringReservationId());
    }

    @Test
    void bookRecurringClassSelfBookingThrowsException() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);

        // Act
        final ReservationSelfBookingException rejected = assertThrows(ReservationSelfBookingException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, mockTutor.getUser(), Language.EN, TIME_START_INSTANT, TIME_END_INSTANT));

        // Assert
        assertEquals(ReservationRejection.SELF_BOOKING, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void bookRecurringClassWithAPausedTutorThrowsNotFound() {
        // Arrange
        final Tutor paused = mockTutor.toBuilder().published(false).build();
        when(tutorService.getPublishedById(paused.getId())).thenReturn(paused);

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class, () ->
                recurringReservationService.bookRecurringClass(
                        paused.getId(), mockStudent, Language.EN, TIME_START_INSTANT, TIME_END_INSTANT));

        // Assert
        assertEquals(TUTOR_ID, thrown.getTutorId());
    }

    @Test
    void bookRecurringClassLanguageNotOfferedThrowsException() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);

        // Act
        final TutorLanguageNotOfferedException rejected = assertThrows(TutorLanguageNotOfferedException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, mockStudent, Language.DE, TIME_START_INSTANT, TIME_END_INSTANT));

        // Assert
        assertEquals(ReservationRejection.LANGUAGE_NOT_OFFERED, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
        assertEquals(Language.DE, rejected.getLanguage());
    }

    @Test
    void bookRecurringClassOutsideAvailabilityThrowsException() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);

        // Act
        final ReservationOutsideAvailabilityException rejected = assertThrows(ReservationOutsideAvailabilityException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, mockStudent, Language.EN, FRIDAY_START_INSTANT, FRIDAY_END_INSTANT));

        // Assert
        assertEquals(ReservationRejection.OUTSIDE_AVAILABILITY, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void bookRecurringClassNotAlignedToTheGridIsRefused() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        final OffsetDateTime start = ZonedDateTime.of(A_TUESDAY, LocalTime.of(10, 15), ZONE).toOffsetDateTime();
        final OffsetDateTime end = ZonedDateTime.of(A_TUESDAY, LocalTime.of(11, 15), ZONE).toOffsetDateTime();

        // Act
        final ReservationOutsideAvailabilityException rejected = assertThrows(ReservationOutsideAvailabilityException.class, () ->
                recurringReservationService.bookRecurringClass(TUTOR_ID, mockStudent, Language.EN, start, end));

        // Assert
        assertEquals(ReservationRejection.OUTSIDE_AVAILABILITY, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void bookRecurringClassEndingBeforeItStartsIsRefused() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        final OffsetDateTime start = ZonedDateTime.of(A_TUESDAY, LocalTime.of(11, 0), ZONE).toOffsetDateTime();
        final OffsetDateTime end = ZonedDateTime.of(A_TUESDAY, LocalTime.of(10, 0), ZONE).toOffsetDateTime();

        // Act
        final ReservationOutsideAvailabilityException rejected = assertThrows(ReservationOutsideAvailabilityException.class, () ->
                recurringReservationService.bookRecurringClass(TUTOR_ID, mockStudent, Language.EN, start, end));

        // Assert
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void bookRecurringClassLongerThanTheMaximumDurationIsRefused() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        final LocalDate aWednesday = A_TUESDAY.plusDays(1);
        final OffsetDateTime start = ZonedDateTime.of(aWednesday, LocalTime.of(14, 0), ZONE).toOffsetDateTime();
        final OffsetDateTime end = ZonedDateTime.of(aWednesday, LocalTime.of(17, 30), ZONE).toOffsetDateTime();

        // Act
        final ReservationTooLongException rejected = assertThrows(ReservationTooLongException.class, () ->
                recurringReservationService.bookRecurringClass(TUTOR_ID, mockStudent, Language.EN, start, end));

        // Assert
        assertEquals(ReservationRejection.MAX_DURATION_EXCEEDED, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void bookRecurringClassEndingAtMidnightIsAccepted() {
        // Arrange
        final Tutor lateTutor = mockTutor.toBuilder()
                .availability(Collections.singletonList(
                        new WeeklyTimeRange((short) 1, LocalTime.of(21, 0), WeeklyTimeRange.END_OF_DAY)))
                .build();
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(lateTutor);
        when(recurringReservationDao.countPendingByTutorAndStudent(any(Tutor.class), any(User.class))).thenReturn(0);
        when(recurringReservationDao.hasOverlappingReservation(any(), anyShort(), any(), any())).thenReturn(false);
        final OffsetDateTime start = ZonedDateTime.of(A_TUESDAY, LocalTime.of(23, 0), ZONE).toOffsetDateTime();
        final OffsetDateTime end = ZonedDateTime.of(A_TUESDAY.plusDays(1), LocalTime.MIDNIGHT, ZONE).toOffsetDateTime();
        final RecurringReservation created = new RecurringReservation(100L, lateTutor, mockStudent, Language.EN, TUESDAY_UTC,
                TIME_START_UTC, TIME_END_UTC, LocalDate.now().plusDays(2), ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.create(any(), any(), any(), anyShort(), any(), any(), any(), any(), anyString()))
                .thenReturn(created);

        // Act
        final RecurringReservation result = recurringReservationService.bookRecurringClass(
                TUTOR_ID, mockStudent, Language.EN, start, end);

        // Assert
        assertEquals(100L, result.getRecurringReservationId());
    }

    @Test
    void bookRecurringClassTooManyPendingThrowsException() {
        // Arrange
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        when(recurringReservationDao.countPendingByTutorAndStudent(any(Tutor.class), any(User.class))).thenReturn(3);

        // Act
        final ReservationTooManyPendingRequestsException rejected = assertThrows(ReservationTooManyPendingRequestsException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, mockStudent, Language.EN, TIME_START_INSTANT, TIME_END_INSTANT));

        // Assert
        assertEquals(ReservationRejection.TOO_MANY_PENDING_REQUESTS, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void bookRecurringClassOverlappingRecurringThrowsConflict() {
        // Arrange
        when(recurringReservationDao.countPendingByTutorAndStudent(any(Tutor.class), any(User.class))).thenReturn(0);
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(mockTutor);
        when(recurringReservationDao.hasOverlappingReservation(mockTutor, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC)).thenReturn(true);

        // Act
        final ReservationConflictException rejected = assertThrows(ReservationConflictException.class, () ->
                recurringReservationService.bookRecurringClass(
                        TUTOR_ID, mockStudent, Language.EN, TIME_START_INSTANT, TIME_END_INSTANT));

        // Assert
        assertEquals(ReservationRejection.CONFLICT, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void calculateFirstClassDateReturnsNextOccurrence() {
        // Arrange
        final short weekday = TUESDAY;

        // Act
        final LocalDate result = recurringReservationService.calculateFirstClassDate(weekday, 1, ZONE);

        // Assert
        final LocalDate expectedNextTuesday = LocalDate.now(ZONE).plusDays(1)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.TUESDAY));
        assertEquals(expectedNextTuesday, result);
    }

    @Test
    void calculateFirstClassDateRespectsMinAdvanceDays() {
        // Arrange
        final short weekday = TUESDAY;
        final int minAdvanceDays = 5;

        // Act
        final LocalDate result = recurringReservationService.calculateFirstClassDate(weekday, minAdvanceDays, ZONE);

        // Assert
        final LocalDate earliest = LocalDate.now(ZONE).plusDays(minAdvanceDays);
        final LocalDate expectedTuesday = earliest.with(TemporalAdjusters.nextOrSame(DayOfWeek.TUESDAY));
        assertEquals(expectedTuesday, result);
        assertFalse(result.isBefore(earliest));
    }

    @Test
    void getConflictingSingleReservationsReturnsOverlappingReservationsOnSameWeekday() {
        // Arrange
        final LocalDate firstClassDateUtc = LocalDate.of(2026, 11, 3);
        final RecurringReservation r = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDateUtc, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        final OffsetDateTime singleStart1 = ZonedDateTime.of(LocalDate.of(2026, 11, 3), TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final OffsetDateTime singleEnd1 = ZonedDateTime.of(LocalDate.of(2026, 11, 3), TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final Reservation conflictingReservation = new Reservation(
                1L, mockTutor, mockStudent, Language.EN, singleStart1, singleEnd1,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        // Reservation on different weekday (e.g. Wednesday Nov 4)
        final OffsetDateTime wedStart = singleStart1.plusDays(1);
        final OffsetDateTime wedEnd = singleEnd1.plusDays(1);
        final Reservation nonConflictingDay = new Reservation(
                2L, mockTutor, mockStudent, Language.EN, wedStart, wedEnd,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        // Reservation at different time (e.g. Tuesday 15:00-16:00 UTC)
        final OffsetDateTime laterStart = singleStart1.plusHours(4);
        final OffsetDateTime laterEnd = singleEnd1.plusHours(4);
        final Reservation nonConflictingTime = new Reservation(
                3L, mockTutor, mockStudent, Language.EN, laterStart, laterEnd,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        // Reservation before first class date (e.g. Tuesday Oct 27)
        final OffsetDateTime pastStart = singleStart1.minusWeeks(1);
        final OffsetDateTime pastEnd = singleEnd1.minusWeeks(1);
        final Reservation pastReservation = new Reservation(
                4L, mockTutor, mockStudent, Language.EN, pastStart, pastEnd,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        final OffsetDateTime from = firstClassDateUtc.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        final List<Reservation> candidates = Arrays.asList(
                conflictingReservation, nonConflictingDay, nonConflictingTime, pastReservation);
        when(reservationService.findActiveByTutorFrom(
                mockTutor, from, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(candidates, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, candidates.size()));

        // Act
        final List<Reservation> conflicts = recurringReservationService.getConflictingSingleReservations(r);

        // Assert
        assertEquals(1, conflicts.size());
        assertEquals(conflictingReservation, conflicts.get(0));
    }

    @Test
    void getConflictingSingleReservationsCollectsConflictsAcrossAllPages() {
        // Arrange
        final int total = CalendarMonthDTO.CALENDAR_PAGE_SIZE + 1;
        final LocalDate firstClassDateUtc = LocalDate.of(2026, 11, 3);
        final RecurringReservation r = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDateUtc, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        final OffsetDateTime week1Start = ZonedDateTime.of(firstClassDateUtc, TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final Reservation conflictPage1 = new Reservation(
                1L, mockTutor, mockStudent, Language.EN, week1Start, week1Start.plusHours(1),
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final OffsetDateTime week2Start = week1Start.plusWeeks(1);
        final Reservation conflictPage2 = new Reservation(
                2L, mockTutor, mockStudent, Language.EN, week2Start, week2Start.plusHours(1),
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final OffsetDateTime from = firstClassDateUtc.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        when(reservationService.findActiveByTutorFrom(mockTutor, from, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(List.of(conflictPage1), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));
        when(reservationService.findActiveByTutorFrom(mockTutor, from, 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(List.of(conflictPage2), 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));

        // Act
        final List<Reservation> conflicts = recurringReservationService.getConflictingSingleReservations(r);

        // Assert
        assertEquals(List.of(conflictPage1, conflictPage2), conflicts);
    }

    @Test
    void getPendingConflictsForTutorReturnsConflictsGroupedByRecurringId() {
        // Arrange
        final LocalDate firstClassDate1 = LocalDate.of(2026, 11, 3); // Tuesday
        final RecurringReservation r1 = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDate1, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        final LocalDate firstClassDate2 = LocalDate.of(2026, 11, 4); // Wednesday
        final RecurringReservation r2 = new RecurringReservation(
                101L, mockTutor, mockStudent, Language.EN, (short) 2, TIME_START_UTC, TIME_END_UTC,
                firstClassDate2, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        when(recurringReservationDao.findActiveByUser(mockTutor.getUser(), CalendarRole.TUTOR,
                ReservationState.PENDING, null, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Arrays.asList(r1, r2), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 2));

        final OffsetDateTime singleStart1 = ZonedDateTime.of(LocalDate.of(2026, 11, 3), TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final OffsetDateTime singleEnd1 = ZonedDateTime.of(LocalDate.of(2026, 11, 3), TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final Reservation conflict1 = new Reservation(
                10L, mockTutor, mockStudent, Language.EN, singleStart1, singleEnd1,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        final OffsetDateTime singleStart2 = ZonedDateTime.of(LocalDate.of(2026, 11, 4), TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final OffsetDateTime singleEnd2 = ZonedDateTime.of(LocalDate.of(2026, 11, 4), TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final Reservation conflict2 = new Reservation(
                20L, mockTutor, mockStudent, Language.EN, singleStart2, singleEnd2,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        when(reservationService.findActiveByTutorBetween(
                any(Tutor.class), any(), isNull(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(Arrays.asList(conflict1, conflict2), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 2));

        // Act
        final Map<Long, List<Reservation>> conflictsMap =
                recurringReservationService.getPendingConflictsForTutor(mockTutor.getUser(), null);

        // Assert
        assertEquals(2, conflictsMap.size());
        assertEquals(1, conflictsMap.get(100L).size());
        assertEquals(10L, conflictsMap.get(100L).get(0).getReservationId());
        assertEquals(1, conflictsMap.get(101L).size());
        assertEquals(20L, conflictsMap.get(101L).get(0).getReservationId());
    }

    @Test
    void getPendingConflictsForTutorReturnsEmptyMapWhenNoPendingRecurring() {
        // Arrange
        when(recurringReservationDao.findActiveByUser(mockTutor.getUser(), CalendarRole.TUTOR,
                ReservationState.PENDING, null, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.emptyList(), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 0));

        // Act
        final Map<Long, List<Reservation>> conflictsMap =
                recurringReservationService.getPendingConflictsForTutor(mockTutor.getUser(), null);

        // Assert
        assertTrue(conflictsMap.isEmpty());
    }

    /** The window the caller asks for is what the singles are read in: only the ones before `until` clash. */
    @Test
    void getPendingConflictsForTutorOnlyConsidersTheSinglesBeforeUntil() {
        // Arrange
        final RecurringReservation r1 = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                LocalDate.of(2026, 11, 3), ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final OffsetDateTime until = ZonedDateTime.of(LocalDate.of(2026, 12, 1), LocalTime.MIDNIGHT, ZoneOffset.UTC)
                .toOffsetDateTime();
        final OffsetDateTime from = LocalDate.of(2026, 11, 3).atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        when(recurringReservationDao.findActiveByUser(mockTutor.getUser(), CalendarRole.TUTOR,
                ReservationState.PENDING, LocalDate.of(2026, 12, 1), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(List.of(r1), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 1));
        final Reservation beforeUntil = new Reservation(
                10L, mockTutor, mockStudent, Language.EN,
                ZonedDateTime.of(LocalDate.of(2026, 11, 3), TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime(),
                ZonedDateTime.of(LocalDate.of(2026, 11, 3), TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime(),
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(reservationService.findActiveByTutorBetween(
                mockTutor, from, until, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(List.of(beforeUntil), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 1));

        // Act
        final Map<Long, List<Reservation>> conflictsMap =
                recurringReservationService.getPendingConflictsForTutor(mockTutor.getUser(), until);

        // Assert
        assertEquals(List.of(beforeUntil), conflictsMap.get(100L));
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        // Arrange
        when(recurringReservationDao.findById(999L)).thenReturn(Optional.empty());

        // Act
        final RecurringReservationNotFoundException thrown = assertThrows(RecurringReservationNotFoundException.class, () ->
                recurringReservationService.getById(999L));

        // Assert
        assertEquals(999L, thrown.getRecurringReservationId());
    }

    @Test
    void getRecurringBookedGridMarksRecurringReservationsUnconditionally() {
        // Arrange
        final LocalDate deferredFirstClass = LocalDate.of(2026, 10, 27);
        final RecurringReservation r = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                deferredFirstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findActiveByTutor(mockTutor, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(r), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 1));

        final LocalDate week1Start = LocalDate.of(2026, 10, 15);

        // Act
        final ar.edu.itba.paw.model.WeeklyGrid grid = recurringReservationService.getRecurringBookedGrid(
                mockTutor, ZONE, week1Start);

        // Assert
        assertTrue(grid.getCells()[TUESDAY][20], "Recurring calendar must mark active recurring class as busy unconditionally");
    }

    @Test
    void getEffectiveRecurringBookedGridDoesNotMarkDatesBeforeFirstClassDate() {
        // Arrange
        final LocalDate deferredFirstClass = LocalDate.of(2026, 10, 27);
        final RecurringReservation r = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                deferredFirstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findActiveByTutor(mockTutor, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(r), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 1));

        final LocalDate week1Start = LocalDate.of(2026, 10, 15);

        // Act
        final ar.edu.itba.paw.model.WeeklyGrid grid1 = recurringReservationService.getEffectiveRecurringBookedGrid(
                mockTutor, ZONE, week1Start);

        // Assert
        assertFalse(grid1.getCells()[TUESDAY][20], "Day 20 must NOT be marked in single mode since recurring class starts on Day 27");
    }

    @Test
    void getEffectiveRecurringBookedGridMarksDatesOnOrAfterFirstClassDate() {
        // Arrange
        final LocalDate deferredFirstClass = LocalDate.of(2026, 10, 27);
        final RecurringReservation r = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                deferredFirstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findActiveByTutor(mockTutor, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(r), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 1));

        final LocalDate week2Start = LocalDate.of(2026, 10, 22);

        // Act
        final ar.edu.itba.paw.model.WeeklyGrid grid2 = recurringReservationService.getEffectiveRecurringBookedGrid(
                mockTutor, ZONE, week2Start);

        // Assert
        assertTrue(grid2.getCells()[TUESDAY][20], "Day 27 MUST be marked as busy since recurring class starts on Day 27");
    }

    @Test
    void getRecurringBookedGridMarksRecurringReservationsAcrossAllPages() {
        // Arrange
        final int total = CalendarMonthDTO.CALENDAR_PAGE_SIZE + 1;
        final LocalDate firstClass = LocalDate.of(2026, 10, 27);
        final RecurringReservation page1Item = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final RecurringReservation page2Item = new RecurringReservation(
                101L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC,
                TIME_START_UTC.plusHours(2), TIME_END_UTC.plusHours(2),
                firstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findActiveByTutor(mockTutor, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(page1Item), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));
        when(recurringReservationDao.findActiveByTutor(mockTutor, 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(page2Item), 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));

        // Act
        final ar.edu.itba.paw.model.WeeklyGrid grid = recurringReservationService.getRecurringBookedGrid(
                mockTutor, ZONE, LocalDate.of(2026, 10, 26));

        // Assert
        assertTrue(grid.getCells()[TUESDAY][20]);
        assertTrue(grid.getCells()[TUESDAY][24]);
    }

    @Test
    void getEffectiveRecurringBookedGridMarksDatesAcrossAllPages() {
        // Arrange
        final int total = CalendarMonthDTO.CALENDAR_PAGE_SIZE + 1;
        final LocalDate firstClass = LocalDate.of(2026, 10, 27);
        final RecurringReservation page1Item = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final RecurringReservation page2Item = new RecurringReservation(
                101L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC,
                TIME_START_UTC.plusHours(2), TIME_END_UTC.plusHours(2),
                firstClass, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findActiveByTutor(mockTutor, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(page1Item), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));
        when(recurringReservationDao.findActiveByTutor(mockTutor, 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(page2Item), 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));

        // Act
        final ar.edu.itba.paw.model.WeeklyGrid grid = recurringReservationService.getEffectiveRecurringBookedGrid(
                mockTutor, ZONE, LocalDate.of(2026, 10, 22));

        // Assert
        assertTrue(grid.getCells()[TUESDAY][20]);
        assertTrue(grid.getCells()[TUESDAY][24]);
    }

    @Test
    void getPendingConflictsForTutorCollectsPendingSeriesAcrossAllPages() {
        // Arrange
        final int total = CalendarMonthDTO.CALENDAR_PAGE_SIZE + 1;
        final LocalDate firstClassDate1 = LocalDate.of(2026, 11, 3);
        final RecurringReservation r1 = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDate1, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final LocalDate firstClassDate2 = LocalDate.of(2026, 11, 4);
        final RecurringReservation r2 = new RecurringReservation(
                101L, mockTutor, mockStudent, Language.EN, (short) 2, TIME_START_UTC, TIME_END_UTC,
                firstClassDate2, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findActiveByUser(mockTutor.getUser(), CalendarRole.TUTOR,
                ReservationState.PENDING, null, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(r1), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));
        when(recurringReservationDao.findActiveByUser(mockTutor.getUser(), CalendarRole.TUTOR,
                ReservationState.PENDING, null, 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(Collections.singletonList(r2), 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));

        final OffsetDateTime singleStart1 = ZonedDateTime.of(firstClassDate1, TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final OffsetDateTime singleEnd1 = ZonedDateTime.of(firstClassDate1, TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final Reservation conflict1 = new Reservation(
                10L, mockTutor, mockStudent, Language.EN, singleStart1, singleEnd1,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final OffsetDateTime singleStart2 = ZonedDateTime.of(firstClassDate2, TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final OffsetDateTime singleEnd2 = ZonedDateTime.of(firstClassDate2, TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final Reservation conflict2 = new Reservation(
                20L, mockTutor, mockStudent, Language.EN, singleStart2, singleEnd2,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(reservationService.findActiveByTutorBetween(
                any(Tutor.class), any(), isNull(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(Arrays.asList(conflict1, conflict2), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 2));

        // Act
        final Map<Long, List<Reservation>> conflictsMap =
                recurringReservationService.getPendingConflictsForTutor(mockTutor.getUser(), null);

        // Assert
        assertEquals(List.of(conflict1), conflictsMap.get(100L));
        assertEquals(List.of(conflict2), conflictsMap.get(101L));
    }

    @Test
    void getPendingConflictsForTutorCollectsSingleReservationsAcrossAllPages() {
        // Arrange
        final int total = CalendarMonthDTO.CALENDAR_PAGE_SIZE + 1;
        final LocalDate firstClassDate = LocalDate.of(2026, 11, 3);
        final RecurringReservation r1 = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDate, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findActiveByUser(mockTutor.getUser(), CalendarRole.TUTOR,
                ReservationState.PENDING, null, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(List.of(r1), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 1));

        final OffsetDateTime week1Start = ZonedDateTime.of(firstClassDate, TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final Reservation conflictPage1 = new Reservation(
                10L, mockTutor, mockStudent, Language.EN, week1Start, week1Start.plusHours(1),
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final OffsetDateTime week2Start = week1Start.plusWeeks(1);
        final Reservation conflictPage2 = new Reservation(
                11L, mockTutor, mockStudent, Language.EN, week2Start, week2Start.plusHours(1),
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(reservationService.findActiveByTutorBetween(
                any(Tutor.class), any(), isNull(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(List.of(conflictPage1), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));
        when(reservationService.findActiveByTutorBetween(
                any(Tutor.class), any(), isNull(), eq(2), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(List.of(conflictPage2), 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));

        // Act
        final Map<Long, List<Reservation>> conflictsMap =
                recurringReservationService.getPendingConflictsForTutor(mockTutor.getUser(), null);

        // Assert
        assertEquals(List.of(conflictPage1, conflictPage2), conflictsMap.get(100L));
    }

    @Test
    void updateConfirmingWithTwoConflictingSinglesStillReturnsTheConfirmedSeries() {
        // Arrange
        final LocalDate firstClassDateUtc = LocalDate.of(2026, 11, 3);
        final RecurringReservation pending = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDateUtc, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final RecurringReservation confirmed = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDateUtc, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final Reservation first = new Reservation(
                55L, mockTutor, mockStudent, Language.EN,
                ZonedDateTime.of(firstClassDateUtc, TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime(),
                ZonedDateTime.of(firstClassDateUtc, TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime(),
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        final Reservation second = new Reservation(
                56L, mockTutor, mockStudent, Language.EN,
                ZonedDateTime.of(firstClassDateUtc.plusWeeks(1), TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime(),
                ZonedDateTime.of(firstClassDateUtc.plusWeeks(1), TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime(),
                ReservationState.PENDING, new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findById(100L))
                .thenReturn(Optional.of(pending), Optional.of(confirmed));
        when(reservationService.findActiveByTutorFrom(
                any(Tutor.class), any(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(List.of(first, second), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 2));
        when(reservationService.cancelAllByTutor(List.of(first, second))).thenReturn(List.of(first, second));
        when(recurringReservationDao.confirm(pending)).thenReturn(1);

        // Act
        final RecurringReservation result = recurringReservationService.update(100L, ReservationUpdateDTO.of(ReservationState.CONFIRMED, false, null));

        // Assert
        assertEquals(100L, result.getRecurringReservationId());
        assertEquals(ReservationState.CONFIRMED, result.getState());
    }

    @Test
    void updateConfirmingPropagatesExceptionWhenCancellingConflictFails() {
        // Arrange
        final LocalDate firstClassDateUtc = LocalDate.of(2026, 11, 3);
        final RecurringReservation pending = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY_UTC, TIME_START_UTC, TIME_END_UTC,
                firstClassDateUtc, ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        final OffsetDateTime singleStart = ZonedDateTime.of(LocalDate.of(2026, 11, 3), TIME_START_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final OffsetDateTime singleEnd = ZonedDateTime.of(LocalDate.of(2026, 11, 3), TIME_END_UTC, ZoneOffset.UTC).toOffsetDateTime();
        final Reservation conflictingSingle = new Reservation(
                55L, mockTutor, mockStudent, Language.EN, singleStart, singleEnd,
                ReservationState.CONFIRMED, new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(pending));
        when(reservationService.findActiveByTutorFrom(
                any(Tutor.class), any(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(Collections.singletonList(conflictingSingle), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 1));
        when(reservationService.cancelAllByTutor(List.of(conflictingSingle)))
                .thenThrow(new IllegalStateException("Cancellation failed"));

        // Act
        final IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> recurringReservationService.update(100L, ReservationUpdateDTO.of(ReservationState.CONFIRMED, false, null)));

        // Assert
        assertEquals("Cancellation failed", thrown.getMessage());
    }

    @Test
    void updateConfirmingWhenDaoReturnsZeroThrowsNotFound() {
        // Arrange
        final RecurringReservation pending = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(pending));
        when(reservationService.findActiveByTutorFrom(
                any(Tutor.class), any(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(Collections.emptyList(), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 0));
        when(recurringReservationDao.confirm(pending)).thenReturn(0);

        // Act
        final RecurringReservationNotFoundException thrown = assertThrows(RecurringReservationNotFoundException.class,
                () -> recurringReservationService.update(100L, ReservationUpdateDTO.of(ReservationState.CONFIRMED, false, null)));

        // Assert
        assertEquals(100L, thrown.getRecurringReservationId());
    }

    @Test
    void updateThrowsWhenTheRecurringReservationDoesNotExist() {
        // Arrange
        when(recurringReservationDao.findById(999L)).thenReturn(Optional.empty());

        // Act
        final RecurringReservationNotFoundException thrown = assertThrows(RecurringReservationNotFoundException.class,
                () -> recurringReservationService.update(999L, ReservationUpdateDTO.of(null, true, "Av. Cabildo 2040, Belgrano")));

        // Assert
        assertEquals(999L, thrown.getRecurringReservationId());
    }

    @ParameterizedTest
    @EnumSource(value = ReservationState.class, names = "CONFIRMED", mode = EnumSource.Mode.EXCLUDE)
    void updateToAnyStatusOtherThanConfirmedIsRefused(final ReservationState target) {
        // Arrange
        final RecurringReservation pending = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(pending));

        // Act
        final InvalidReservationTransitionException thrown = assertThrows(InvalidReservationTransitionException.class,
                () -> recurringReservationService.update(100L, ReservationUpdateDTO.of(target, false, null)));

        // Assert
        assertEquals(target, thrown.getTarget());
        assertEquals(100L, thrown.getReservationId());
    }

    @Test
    void cancelByTheStudentReturnsTheSeries() {
        // Arrange
        final RecurringReservation series = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(series));

        // Act
        final RecurringReservation cancelled = recurringReservationService.cancel(100L, mockStudent);

        // Assert
        assertEquals(100L, cancelled.getRecurringReservationId());
    }

    @Test
    void cancelByTheTutorReturnsTheSeries() {
        // Arrange
        final RecurringReservation series = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, TUESDAY, TIME_START, TIME_END,
                LocalDate.now(), ReservationState.PENDING,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());
        when(recurringReservationDao.findById(100L)).thenReturn(Optional.of(series));

        // Act
        final RecurringReservation cancelled = recurringReservationService.cancel(100L, mockTutor.getUser());

        // Assert
        assertEquals(100L, cancelled.getRecurringReservationId());
    }

    @Test
    void notifyNextDayReservationsReturnsCountOfNotifiedReservations() {
        // Arrange
        final LocalDate tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        final short weekday = (short) (tomorrow.getDayOfWeek().getValue() - 1);
        final RecurringReservation r = new RecurringReservation(
                100L, mockTutor, mockStudent, Language.EN, weekday, TIME_START_UTC, TIME_END_UTC,
                tomorrow, ReservationState.CONFIRMED,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now());

        final PageDTO<RecurringReservation> page = new PageDTO<>(Collections.singletonList(r), 1, NotificationService.NOTIFICATION_PAGE_SIZE, 1);
        when(recurringReservationDao.findConfirmedInWeekday(weekday, tomorrow, 1, NotificationService.NOTIFICATION_PAGE_SIZE))
                .thenReturn(page);

        // Act
        final int notified = recurringReservationService.notifyNextDayReservations();

        // Assert
        assertEquals(1, notified);
    }

}
