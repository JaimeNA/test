package ar.edu.itba.paw.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.CalendarEntryDTO;
import ar.edu.itba.paw.model.dto.CalendarMonthDTO;
import ar.edu.itba.paw.model.dto.PageDTO;

@ExtendWith(MockitoExtension.class)
class CalendarServiceImplTest {

    private static final long USER_ID = 1L;
    private static final long OTHER_ID = 2L;
    private static final ZoneId BUENOS_AIRES = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final YearMonth NOVEMBER = YearMonth.of(2026, 11);
    private static final YearMonth MARCH_2020 = YearMonth.of(2020, 3);
    private static final short TUESDAY = 1;
    private static final short WEDNESDAY = 2;

    @Mock
    private ReservationService reservationService;
    @Mock
    private RecurringReservationService recurringReservationService;

    @InjectMocks
    private CalendarServiceImpl calendarService;

    private User user;
    private User other;
    private Tutor userAsTutor;
    private Tutor otherAsTutor;

    @BeforeEach
    void setUp() {
        user = new User(USER_ID, "u@test.com", "hash", "User", null, AppLocale.ES, BUENOS_AIRES, OffsetDateTime.now(), true);
        other = new User(OTHER_ID, "o@test.com", "hash", "Other", null, AppLocale.ES, BUENOS_AIRES, OffsetDateTime.now(), true);
        userAsTutor = Tutor.builder(USER_ID).user(user).build();
        otherAsTutor = Tutor.builder(OTHER_ID).user(other).build();
    }

    private Reservation single(final long id, final Tutor tutor, final User student, final OffsetDateTime start,
                               final ReservationState state) {
        return new Reservation(id, tutor, student, Language.EN, start, start.plusHours(1), state,
                new BigDecimal("1000"), "ARS", OffsetDateTime.parse("2026-11-01T10:00:00Z"));
    }

    private RecurringReservation series(final long id, final Tutor tutor, final User student, final short weekday,
                                        final LocalTime from, final LocalTime to, final LocalDate firstClass,
                                        final ReservationState state) {
        return new RecurringReservation(id, tutor, student, Language.EN, weekday, from, to, firstClass, state,
                new BigDecimal("1000"), "ARS", OffsetDateTime.parse("2020-01-01T00:00:00Z"));
    }

    private void stubSingles(final Reservation... reservations) {
        final List<Reservation> list = Arrays.asList(reservations);
        when(reservationService.findByUserBetween(
                any(), any(), any(), any(), any(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(list, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, list.size()));
    }

    private void stubSeries(final RecurringReservation... recurring) {
        final List<RecurringReservation> list = Arrays.asList(recurring);
        when(recurringReservationService.findActiveByUser(
                any(), any(), any(), any(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(list, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, list.size()));
    }

    private static List<LocalDate> days(final CalendarMonthDTO month) {
        return new ArrayList<>(month.getEntriesByDay().keySet());
    }

    @Test
    void getMonthAsksForTheMonthWindowInTheViewerZone() {
        // Arrange
        final OffsetDateTime from = OffsetDateTime.parse("2026-11-01T00:00:00-03:00");
        final OffsetDateTime to = OffsetDateTime.parse("2026-12-01T00:00:00-03:00");
        final Reservation reservation =
                single(10L, otherAsTutor, user, OffsetDateTime.parse("2026-12-01T02:30:00Z"), ReservationState.CONFIRMED);
        when(reservationService.findByUserBetween(
                user, from, to, null, null, 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE))
                .thenReturn(new PageDTO<>(
                        Collections.singletonList(reservation), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, 1));
        stubSeries();

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, BUENOS_AIRES, null, null);

        // Assert
        assertEquals(Collections.singletonList(LocalDate.of(2026, 11, 30)), days(result));
    }

    @Test
    void getMonthCollectsSingleReservationsAcrossAllPages() {
        // Arrange
        final int total = CalendarMonthDTO.CALENDAR_PAGE_SIZE + 1;
        final Reservation firstPageItem =
                single(10L, otherAsTutor, user, OffsetDateTime.parse("2026-11-05T12:00:00Z"), ReservationState.CONFIRMED);
        final Reservation secondPageItem =
                single(11L, otherAsTutor, user, OffsetDateTime.parse("2026-11-20T12:00:00Z"), ReservationState.CONFIRMED);
        when(reservationService.findByUserBetween(
                any(), any(), any(), any(), any(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(
                        Collections.singletonList(firstPageItem), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));
        when(reservationService.findByUserBetween(
                any(), any(), any(), any(), any(), eq(2), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(
                        Collections.singletonList(secondPageItem), 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));
        stubSeries();

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(Arrays.asList(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 20)), days(result));
    }

    @Test
    void getMonthCollectsRecurringSeriesAcrossAllPages() {
        // Arrange
        stubSingles();
        final int total = CalendarMonthDTO.CALENDAR_PAGE_SIZE + 1;
        final RecurringReservation firstPageSeries = series(5L, otherAsTutor, user, TUESDAY,
                LocalTime.of(18, 0), LocalTime.of(19, 0), LocalDate.of(2026, 11, 24), ReservationState.CONFIRMED);
        final RecurringReservation secondPageSeries = series(6L, otherAsTutor, user, WEDNESDAY,
                LocalTime.of(18, 0), LocalTime.of(19, 0), LocalDate.of(2026, 11, 25), ReservationState.CONFIRMED);
        when(recurringReservationService.findActiveByUser(
                any(), any(), any(), any(), eq(1), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(
                        Collections.singletonList(firstPageSeries), 1, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));
        when(recurringReservationService.findActiveByUser(
                any(), any(), any(), any(), eq(2), eq(CalendarMonthDTO.CALENDAR_PAGE_SIZE)))
                .thenReturn(new PageDTO<>(
                        Collections.singletonList(secondPageSeries), 2, CalendarMonthDTO.CALENDAR_PAGE_SIZE, total));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(Arrays.asList(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 25)), days(result));
    }

    @Test
    void getMonthExpandsAWeeklySeriesIntoEveryMatchingWeekday() {
        // Arrange
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2026, 10, 1), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(Arrays.asList(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 24)), days(result));
        assertTrue(result.getEntriesByDay().values().stream()
                .allMatch(list -> list.size() == 1 && list.get(0).isRecurring()));
    }

    @Test
    void getMonthPlacesASeriesCrossingMidnightOnTheViewersLocalDay() {
        // Arrange
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, WEDNESDAY, LocalTime.of(1, 0), LocalTime.of(2, 0),
                LocalDate.of(2026, 10, 1), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, BUENOS_AIRES, null, null);

        // Assert: Wednesday 01:00 UTC is Tuesday 22:00 in Buenos Aires
        assertEquals(Arrays.asList(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 24)), days(result));
    }

    @Test
    void getMonthSkipsOccurrencesBeforeTheFirstClassDate() {
        // Arrange
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2026, 11, 17), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(Arrays.asList(LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 24)), days(result));
    }

    @Test
    void getMonthShowsNoOccurrencesOfASeriesBeforeItsFirstClassDateMonth() {
        // Arrange
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2026, 10, 6), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, YearMonth.of(2026, 9), ZoneOffset.UTC, null, null);

        // Assert
        assertTrue(result.getEntriesByDay().isEmpty());
    }

    @Test
    void getMonthDropsPastOccurrencesOfAPendingSeries() {
        // Arrange
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2020, 3, 3), ReservationState.PENDING));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, MARCH_2020, ZoneOffset.UTC, null, null);

        // Assert
        assertTrue(result.getEntriesByDay().isEmpty());
    }

    @Test
    void getMonthKeepsPastOccurrencesOfAConfirmedSeries() {
        // Arrange
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2020, 3, 3), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, MARCH_2020, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(5, result.getEntriesByDay().size());
    }

    @Test
    void getMonthMarksTheRoleOfEachEntry() {
        // Arrange
        stubSingles(
                single(10L, userAsTutor, other, OffsetDateTime.parse("2026-11-05T12:00:00Z"), ReservationState.CONFIRMED),
                single(11L, otherAsTutor, user, OffsetDateTime.parse("2026-11-06T12:00:00Z"), ReservationState.CONFIRMED));
        stubSeries(
                series(20L, userAsTutor, other, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                        LocalDate.of(2026, 11, 24), ReservationState.CONFIRMED),
                series(21L, otherAsTutor, user, WEDNESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                        LocalDate.of(2026, 11, 25), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        final Map<LocalDate, List<CalendarEntryDTO>> byDay = result.getEntriesByDay();
        assertEquals(CalendarRole.TUTOR, byDay.get(LocalDate.of(2026, 11, 5)).get(0).getRole());
        assertEquals(CalendarRole.STUDENT, byDay.get(LocalDate.of(2026, 11, 6)).get(0).getRole());
        assertEquals(CalendarRole.TUTOR, byDay.get(LocalDate.of(2026, 11, 24)).get(0).getRole());
        assertEquals(CalendarRole.STUDENT, byDay.get(LocalDate.of(2026, 11, 25)).get(0).getRole());
    }

    @Test
    void getMonthReturnsAnEmptyMonthWhenThereAreNoClasses() {
        // Arrange
        stubSingles();
        stubSeries();

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, BUENOS_AIRES, null, null);

        // Assert
        assertTrue(result.getEntriesByDay().isEmpty());
        assertEquals(NOVEMBER, result.getMonth());
    }

    @Test
    void getMonthSortsEntriesOfADayByStart() {
        // Arrange
        stubSingles(single(10L, otherAsTutor, user, OffsetDateTime.parse("2026-11-17T20:00:00Z"), ReservationState.CONFIRMED));
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(9, 0), LocalTime.of(10, 0),
                LocalDate.of(2026, 11, 17), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        final List<CalendarEntryDTO> day = result.getEntriesByDay().get(LocalDate.of(2026, 11, 17));
        assertEquals(2, day.size());
        assertTrue(day.get(0).isRecurring());
        assertEquals(10L, day.get(1).getSourceId());
    }

    @Test
    void getMonthIncludesPendingConflictsOfTheTutor() {
        // Arrange
        stubSingles();
        stubSeries();
        final Reservation clash = single(10L, userAsTutor, other, OffsetDateTime.parse("2026-11-17T18:00:00Z"), ReservationState.CONFIRMED);
        when(recurringReservationService.getPendingConflictsForTutor(user, OffsetDateTime.parse("2026-12-01T00:00:00Z")))
                .thenReturn(Collections.singletonMap(5L, Collections.singletonList(clash)));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(Collections.singletonList(clash), result.getConflicts().get(5L));
    }

    @Test
    void getMonthHasNoConflictsWhenFilteringConfirmedClasses() {
        // Arrange
        stubSingles();
        stubSeries();
        final Reservation clash = single(10L, userAsTutor, other, OffsetDateTime.parse("2026-11-17T18:00:00Z"), ReservationState.CONFIRMED);
        lenient().when(recurringReservationService.getPendingConflictsForTutor(any(), any()))
                .thenReturn(Collections.singletonMap(5L, Collections.singletonList(clash)));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, null, ReservationState.CONFIRMED);

        // Assert
        assertTrue(result.getConflicts().isEmpty());
    }

    @Test
    void getMonthHasNoConflictsWhenViewingOnlyTheStudentRole() {
        // Arrange
        stubSingles();
        stubSeries();

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(user, NOVEMBER, ZoneOffset.UTC, CalendarRole.STUDENT, null);

        // Assert
        assertTrue(result.getConflicts().isEmpty());
    }
}
