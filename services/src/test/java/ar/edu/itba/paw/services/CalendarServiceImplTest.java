package ar.edu.itba.paw.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
import java.util.Optional;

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
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;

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
    private UserService userService;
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
        return new Reservation(id, tutor, student, Language.EN, null, start, start.plusHours(1), state,
                new BigDecimal("1000"), "ARS", OffsetDateTime.parse("2026-11-01T10:00:00Z"), null);
    }

    private RecurringReservation series(final long id, final Tutor tutor, final User student, final short weekday,
                                        final LocalTime from, final LocalTime to, final LocalDate firstClass,
                                        final ReservationState state) {
        return new RecurringReservation(id, tutor, student, Language.EN, weekday, from, to, firstClass, state,
                new BigDecimal("1000"), "ARS", OffsetDateTime.parse("2020-01-01T00:00:00Z"), null);
    }

    private void stubUser() {
        when(userService.findById(USER_ID)).thenReturn(Optional.of(user));
    }

    private void stubSingles(final Reservation... reservations) {
        when(reservationService.findByUserBetween(any(), any(), any(), any(), any()))
                .thenReturn(Arrays.asList(reservations));
    }

    private void stubSeries(final RecurringReservation... recurring) {
        when(recurringReservationService.findActiveByUser(any(), any(), any(), any()))
                .thenReturn(Arrays.asList(recurring));
    }

    private static List<LocalDate> days(final CalendarMonthDTO month) {
        return new ArrayList<>(month.getEntriesByDay().keySet());
    }

    @Test
    void getMonthThrowsWhenTheUserDoesNotExist() {
        // Arrange
        when(userService.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException ex = assertThrows(UserNotFoundException.class,
                () -> calendarService.getMonth(USER_ID, NOVEMBER, BUENOS_AIRES, null, null));

        // Assert
        assertEquals(USER_ID, ex.getUserId());
    }

    @Test
    void getMonthAsksForTheMonthWindowInTheViewerZone() {
        // Arrange
        stubUser();
        final OffsetDateTime from = OffsetDateTime.parse("2026-11-01T00:00:00-03:00");
        final OffsetDateTime to = OffsetDateTime.parse("2026-12-01T00:00:00-03:00");
        when(reservationService.findByUserBetween(user, from, to, null, null)).thenReturn(Collections.singletonList(
                single(10L, otherAsTutor, user, OffsetDateTime.parse("2026-12-01T02:30:00Z"), ReservationState.CONFIRMED)));
        stubSeries();

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, BUENOS_AIRES, null, null);

        // Assert
        assertEquals(Collections.singletonList(LocalDate.of(2026, 11, 30)), days(result));
    }

    @Test
    void getMonthExpandsAWeeklySeriesIntoEveryMatchingWeekday() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2026, 10, 1), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(Arrays.asList(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 24)), days(result));
        assertTrue(result.getEntriesByDay().values().stream()
                .allMatch(list -> list.size() == 1 && list.get(0).isRecurring()));
    }

    @Test
    void getMonthPlacesASeriesCrossingMidnightOnTheViewersLocalDay() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, WEDNESDAY, LocalTime.of(1, 0), LocalTime.of(2, 0),
                LocalDate.of(2026, 10, 1), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, BUENOS_AIRES, null, null);

        // Assert: Wednesday 01:00 UTC is Tuesday 22:00 in Buenos Aires
        assertEquals(Arrays.asList(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 24)), days(result));
    }

    @Test
    void getMonthSkipsOccurrencesBeforeTheFirstClassDate() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2026, 11, 17), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(Arrays.asList(LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 24)), days(result));
    }

    @Test
    void getMonthShowsNoOccurrencesOfASeriesBeforeItsFirstClassDateMonth() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2026, 10, 6), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, YearMonth.of(2026, 9), ZoneOffset.UTC, null, null);

        // Assert
        assertTrue(result.getEntriesByDay().isEmpty());
    }

    @Test
    void getMonthDropsPastOccurrencesOfAPendingSeries() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2020, 3, 3), ReservationState.PENDING));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, MARCH_2020, ZoneOffset.UTC, null, null);

        // Assert
        assertTrue(result.getEntriesByDay().isEmpty());
    }

    @Test
    void getMonthKeepsPastOccurrencesOfAConfirmedSeries() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                LocalDate.of(2020, 3, 3), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, MARCH_2020, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(5, result.getEntriesByDay().size());
    }

    @Test
    void getMonthMarksTheRoleOfEachEntry() {
        // Arrange
        stubUser();
        stubSingles(
                single(10L, userAsTutor, other, OffsetDateTime.parse("2026-11-05T12:00:00Z"), ReservationState.CONFIRMED),
                single(11L, otherAsTutor, user, OffsetDateTime.parse("2026-11-06T12:00:00Z"), ReservationState.CONFIRMED));
        stubSeries(
                series(20L, userAsTutor, other, TUESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                        LocalDate.of(2026, 11, 24), ReservationState.CONFIRMED),
                series(21L, otherAsTutor, user, WEDNESDAY, LocalTime.of(18, 0), LocalTime.of(19, 0),
                        LocalDate.of(2026, 11, 25), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, ZoneOffset.UTC, null, null);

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
        stubUser();
        stubSingles();
        stubSeries();

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, BUENOS_AIRES, null, null);

        // Assert
        assertTrue(result.getEntriesByDay().isEmpty());
        assertEquals(NOVEMBER, result.getMonth());
    }

    @Test
    void getMonthSortsEntriesOfADayByStart() {
        // Arrange
        stubUser();
        stubSingles(single(10L, otherAsTutor, user, OffsetDateTime.parse("2026-11-17T20:00:00Z"), ReservationState.CONFIRMED));
        stubSeries(series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(9, 0), LocalTime.of(10, 0),
                LocalDate.of(2026, 11, 17), ReservationState.CONFIRMED));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        final List<CalendarEntryDTO> day = result.getEntriesByDay().get(LocalDate.of(2026, 11, 17));
        assertEquals(2, day.size());
        assertTrue(day.get(0).isRecurring());
        assertEquals(10L, day.get(1).getSourceId());
    }

    @Test
    void getMonthIncludesPendingConflictsOfTheTutor() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries();
        final Reservation clash = single(10L, userAsTutor, other, OffsetDateTime.parse("2026-11-17T18:00:00Z"), ReservationState.CONFIRMED);
        when(recurringReservationService.getPendingConflictsForTutor(USER_ID))
                .thenReturn(Collections.singletonMap(5L, Collections.singletonList(clash)));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, ZoneOffset.UTC, null, null);

        // Assert
        assertEquals(Collections.singletonList(clash), result.getConflicts().get(5L));
    }

    @Test
    void getMonthHasNoConflictsWhenFilteringConfirmedClasses() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries();
        final Reservation clash = single(10L, userAsTutor, other, OffsetDateTime.parse("2026-11-17T18:00:00Z"), ReservationState.CONFIRMED);
        lenient().when(recurringReservationService.getPendingConflictsForTutor(USER_ID))
                .thenReturn(Collections.singletonMap(5L, Collections.singletonList(clash)));

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, ZoneOffset.UTC, null, ReservationState.CONFIRMED);

        // Assert
        assertTrue(result.getConflicts().isEmpty());
    }

    @Test
    void getMonthHasNoConflictsWhenViewingOnlyTheStudentRole() {
        // Arrange
        stubUser();
        stubSingles();
        stubSeries();

        // Act
        final CalendarMonthDTO result = calendarService.getMonth(USER_ID, NOVEMBER, ZoneOffset.UTC, CalendarRole.STUDENT, null);

        // Assert
        assertTrue(result.getConflicts().isEmpty());
    }

    @Test
    void entryExpiresAtIsCreationPlusExpirationWindowForAPendingSingleReservation() {
        // Arrange
        final OffsetDateTime start = OffsetDateTime.parse("2026-11-05T12:00:00Z");
        final Reservation pending = single(10L, otherAsTutor, user, start, ReservationState.PENDING);
        final CalendarEntryDTO entry = new CalendarEntryDTO(CalendarRole.STUDENT, start, start.plusHours(1), pending, null);

        // Act
        final OffsetDateTime expiresAt = entry.getExpiresAt();

        // Assert
        assertEquals(pending.getCreatedAt().plusHours(48), expiresAt);
    }

    @Test
    void entryDoesNotExpireForAConfirmedSingleReservation() {
        // Arrange
        final OffsetDateTime start = OffsetDateTime.parse("2026-11-05T12:00:00Z");
        final Reservation confirmed = single(11L, otherAsTutor, user, start, ReservationState.CONFIRMED);
        final CalendarEntryDTO entry = new CalendarEntryDTO(CalendarRole.STUDENT, start, start.plusHours(1), confirmed, null);

        // Act
        final OffsetDateTime expiresAt = entry.getExpiresAt();

        // Assert
        assertNull(expiresAt);
    }

    @Test
    void entryDoesNotExpireForAPendingWeeklySeries() {
        // Arrange
        final OffsetDateTime start = OffsetDateTime.parse("2026-11-17T09:00:00Z");
        final RecurringReservation weekly = series(5L, otherAsTutor, user, TUESDAY, LocalTime.of(9, 0),
                LocalTime.of(10, 0), LocalDate.of(2026, 11, 17), ReservationState.PENDING);
        final CalendarEntryDTO entry = new CalendarEntryDTO(CalendarRole.STUDENT, start, start.plusHours(1), null, weekly);

        // Act
        final OffsetDateTime expiresAt = entry.getExpiresAt();

        // Assert
        assertNull(expiresAt);
    }
}
