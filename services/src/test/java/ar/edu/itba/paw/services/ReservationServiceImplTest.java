package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.dto.CalendarMonthDTO;
import ar.edu.itba.paw.model.dto.BookingCalendarDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.SlotDTO;
import ar.edu.itba.paw.model.dto.ReservationUpdateDTO;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationRejection;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyGrid;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.InvalidReservationTransitionException;
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationInThePastException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideBookingWindowException;
import ar.edu.itba.paw.model.exceptions.ReservationTooLongException;
import ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException;
import ar.edu.itba.paw.model.exceptions.ReservationRejectedException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.persistence.ReservationDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The agenda of the tutor under test is Monday 09:00-10:00 and Monday
 * 14:00-15:00 on their own clock (Buenos Aires): two blocks with a gap between
 * them, which is what makes the difference between "book what I picked" and
 * "book everything in between" visible. Bookings go on A_MONDAY; the
 * booked-grid tests use 2026-09-14, which is also a Monday.
 */
@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    private static final long TUTOR_ID = 7L;
    private static final long STUDENT_ID = 21L;
    private static final long RESERVATION_ID = 100L;
    private static final String TUTOR_EMAIL = "tutor@mail.com";
    private static final String STUDENT_EMAIL = "ana@mail.com";
    private static final String STUDENT_NAME = "Ana Pérez";
    private static final short MONDAY = 0;
    private static final ZoneId TUTOR_ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    /**
     * The day every booking test books on. Built with previousOrSame(MONDAY)
     * so it is a Monday by construction: a date typed by hand that turns out
     * to be another weekday makes every span "outside the agenda" and hides
     * the reason the test is really about. Year 9999 keeps it in the future.
     */
    private static final LocalDate A_MONDAY = LocalDate.of(9999, 7, 12)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    private static final OffsetDateTime MONDAY_MORNING = onMonday(9, 0);

    /**
     * A Monday guaranteed to fall inside the booking window (tomorrow..+7
     * days): used only by the tests that must actually succeed, or that must
     * fail on a gate *after* the window check. Every other existing test
     * keeps using the far-future MONDAY_MORNING on purpose, since it must
     * fail on an *earlier* gate (availability/language/conflict) regardless
     * of the window.
     */
    private static final LocalDate NEAR_MONDAY = LocalDate.now().plusDays(1)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
    private static final OffsetDateTime NEAR_MONDAY_MORNING =
            ZonedDateTime.of(NEAR_MONDAY, LocalTime.of(9, 0), TUTOR_ZONE).toOffsetDateTime();

    @Mock
    private ReservationDao reservationDao;

    @Mock
    private UserService userService;

    @Mock
    private TutorService tutorService;

    @Mock
    private EmailService emailService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private RecurringReservationService recurringReservationService;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    /** An instant of A_MONDAY at the given hour/minute, on the tutor's own clock. */
    private static OffsetDateTime onMonday(final int hour, final int minute) {
        return ZonedDateTime.of(A_MONDAY, LocalTime.of(hour, minute), TUTOR_ZONE).toOffsetDateTime();
    }

    /** An instant of a given day/hour/minute, on the tutor's own clock. */
    private static OffsetDateTime atTutorZone(final int year, final int month, final int day,
                                               final int hour, final int minute) {
        return ZonedDateTime.of(year, month, day, hour, minute, 0, 0, TUTOR_ZONE).toOffsetDateTime();
    }

	private static final List<WeeklyTimeRange> TUTOR_AVAILABILITY = Arrays.asList(
			new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)),
			new WeeklyTimeRange(MONDAY, LocalTime.of(14, 0), LocalTime.of(15, 0)));

	private static Tutor tutor() {
		return tutor(true);
	}

	private static Tutor tutor(final boolean published) {
		final Tutor tutorRef = Tutor.builder(TUTOR_ID).published(published).build();
		return Tutor.builder(TUTOR_ID)
			.published(published)
			.user(new User(TUTOR_ID, TUTOR_EMAIL, null, "Bruno Díaz", null, AppLocale.ES, TUTOR_ZONE,
					OffsetDateTime.now(), true))
			.languages(Collections.singletonList(new TutorLanguage(
					1L, tutorRef, Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2,
					new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY)))
			.build();
	}

	private static User student() {
		return new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, AppLocale.ES, TUTOR_ZONE,
			OffsetDateTime.now(), true);
	}

	private static Reservation persisted() {
	return new Reservation(RESERVATION_ID, tutor(), student(), Language.EN,
			OffsetDateTime.now(), OffsetDateTime.now(), ReservationState.PENDING,
			new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now());
	}

	private static Reservation reservationEnding(final OffsetDateTime timeEnd, final ReservationState state) {
	return new Reservation(RESERVATION_ID, tutor(), student(), Language.EN,
			timeEnd.minusHours(1), timeEnd, state,
			new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now());
	}

	/**
	 * Only the cases that get past the agenda check reach the insert, and none
	 * of them has a weekly series in the way unless the test says so.
	 */
	private void givenBookingsPersist() {
		lenient().when(reservationDao.create(any(Tutor.class), any(User.class), any(), any(), any(), any(), anyString()))
				.thenReturn(persisted());
		lenient().when(recurringReservationService.hasOverlappingRecurringReservationOnDate(
				any(Tutor.class), any(), anyShort(), any(), any())).thenReturn(false);
	}

    private Reservation book(final OffsetDateTime start, final OffsetDateTime end) {
		when(tutorService.getPublishedByIdForBooking(TUTOR_ID)).thenReturn(tutor());
		lenient().when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(TUTOR_AVAILABILITY);
        return reservationService.createReservation(TUTOR_ID, student(), Language.EN, start, end);
    }

    @Test
    void bookingOneContinuousBlockOfTheAgendaSucceeds() {
        // Arrange
        givenBookingsPersist();
        when(reservationDao.hasOverlappingReservation(any(Tutor.class), any(), any())).thenReturn(false);

        // Act
        final Reservation reservation = book(NEAR_MONDAY_MORNING, NEAR_MONDAY_MORNING.plusHours(1));

        // Assert
        assertEquals(RESERVATION_ID, reservation.getReservationId());
    }

    /**
     * A student in Madrid sees that same Monday 09:00-10:00 block as 14:00-15:00
     * on their own clock and submits it that way; the instant is the same and
     * the agenda is read on the tutor's clock, so it is accepted.
     */
    @Test
    void bookingTheSameBlockWrittenInTheStudentsOwnZoneSucceeds() {
        // Arrange
        givenBookingsPersist();
        when(reservationDao.hasOverlappingReservation(any(Tutor.class), any(), any())).thenReturn(false);
        final OffsetDateTime start = NEAR_MONDAY_MORNING.atZoneSameInstant(MADRID).toOffsetDateTime();

        // Act
        final Reservation reservation = book(start, start.plusHours(1));

        // Assert
        assertEquals(RESERVATION_ID, reservation.getReservationId());
    }

    /**
     * MONDAY_MORNING is year 9999 on purpose (see its javadoc): it matches
     * the tutor's weekly agenda and no other reservation touches it, so the
     * only gate left standing between it and the insert is the window check.
     */
    @Test
    void aSpanBeyondTheBookingWindowIsRefused() {
        // Arrange
        givenBookingsPersist();

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideBookingWindowException.class,
                () -> book(MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.BOOKING_WINDOW_EXCEEDED, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    /**
     * Uses NEAR_MONDAY_MORNING (see NEAR_MONDAY), not the far-future
     * one: this must fail on the pending-cap gate, which sits before the
     * window gate, so the date has to be inside the window or it would be
     * ambiguous which gate actually fired.
     */
    @Test
    void aStudentWithTooManyPendingRequestsIsRefused() {
        // Arrange
        givenBookingsPersist();
        when(reservationDao.countPendingByTutorAndStudent(any(Tutor.class), any(User.class)))
                .thenReturn(ReservationService.MAX_PENDING_PER_STUDENT_TUTOR);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationTooManyPendingRequestsException.class,
                () -> book(NEAR_MONDAY_MORNING, NEAR_MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.TOO_MANY_PENDING_REQUESTS, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void notifyCompletedClassesReturnsHowManyFinishedClassesWereHandled() {
        // Arrange
        final ClassRecord first = mock(ClassRecord.class);
        final ClassRecord second = mock(ClassRecord.class);
        when(reservationDao.findCompletedAwaitingReviewPrompt(any(), anyInt())).thenReturn(List.of(first, second));

        // Act
        final int handled = reservationService.notifyCompletedClasses();

        // Assert
        assertEquals(2, handled);
    }

    @Test
    void notifyCompletedClassesReturnsZeroWhenNoClassIsAwaitingTheInvitation() {
        // Arrange: the DAO is not stubbed, so it finds no class awaiting the invitation

        // Act
        final int handled = reservationService.notifyCompletedClasses();

        // Assert
        assertEquals(0, handled);
    }

    /**
     * The bug this test pins down: picking 09:00 and 14:00 used to travel as the
     * single span 09:00-15:00 and book the five hours in between, which the
     * tutor never offered.
     */
    @Test
    void aSpanStretchingOverTheGapInTheAgendaIsRefused() {
        // Arrange
        givenBookingsPersist();

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideAvailabilityException.class,
                () -> book(MONDAY_MORNING, MONDAY_MORNING.withHour(15)));

        // Assert
        assertEquals(ReservationRejection.OUTSIDE_AVAILABILITY, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void aSpanOnADayTheTutorDoesNotWorkIsRefused() {
        // Arrange
        givenBookingsPersist();
        final OffsetDateTime tuesday = MONDAY_MORNING.plusDays(1);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideAvailabilityException.class, () -> book(tuesday, tuesday.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.OUTSIDE_AVAILABILITY, rejected.getRejection());
    }

    @CsvSource({
            // startHour, startMin, endHour, endMin,  what is wrong with it
            "10,          0,        9,       0,       inverted",
            "9,           0,        9,       0,       empty",
            "9,           10,       9,       40,      not aligned to the 30' grid",
            "8,           30,       9,       30,      starts before the agenda opens",
            "9,           30,       10,      30,      ends after the agenda closes"
    })
    @ParameterizedTest(name = "{4}")
    void aMalformedOrOutOfAgendaSpanIsRefused(final int startHour, final int startMin,
                                               final int endHour, final int endMin, final String reason) {
        // Arrange
        givenBookingsPersist();
        final OffsetDateTime start = onMonday(startHour, startMin);
        final OffsetDateTime end = onMonday(endHour, endMin);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideAvailabilityException.class, () -> book(start, end));

        // Assert
        assertEquals(ReservationRejection.OUTSIDE_AVAILABILITY, rejected.getRejection());
    }

    @Test
    void aSpanSpillingIntoTheNextDayIsRefused() {
        // Arrange
        givenBookingsPersist();
        final OffsetDateTime start = onMonday(9, 0);
        final OffsetDateTime end = start.plusDays(1);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideAvailabilityException.class, () -> book(start, end));

        // Assert
        assertEquals(ReservationRejection.OUTSIDE_AVAILABILITY, rejected.getRejection());
    }

    @Test
    void aSpanAlreadyTakenByAnotherReservationIsRefused() {
        // Arrange
        givenBookingsPersist();
        when(reservationDao.hasOverlappingReservation(any(Tutor.class), any(), any())).thenReturn(true);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationConflictException.class,
                () -> book(MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.CONFLICT, rejected.getRejection());
    }

    @Test
    void aSpanAlreadyTakenByARecurringReservationIsRefused() {
        // Arrange
        givenBookingsPersist();
        when(reservationDao.hasOverlappingReservation(any(Tutor.class), any(), any())).thenReturn(false);
        when(recurringReservationService.hasOverlappingRecurringReservationOnDate(any(Tutor.class), any(), anyShort(), any(), any()))
                .thenReturn(true);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationConflictException.class,
                () -> book(MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.CONFLICT, rejected.getRejection());
    }

    @Test
    void aTutorCannotBookAClassWithThemselves() {
        // Arrange
        givenBookingsPersist();
		when(tutorService.getPublishedByIdForBooking(TUTOR_ID)).thenReturn(tutor());

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationSelfBookingException.class,
                () -> reservationService.createReservation(TUTOR_ID, tutor().getUser(), Language.EN,
                        MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.SELF_BOOKING, rejected.getRejection());
    }

    @Test
    void aSpanThatStartsInThePastIsRefused() {
        // Arrange
        givenBookingsPersist();
        final OffsetDateTime aLongTimeAgo = atTutorZone(2000, 1, 3, 9, 0);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationInThePastException.class,
                () -> book(aLongTimeAgo, aLongTimeAgo.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.PAST_START, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void aLanguageTheTutorDoesNotTeachIsRefused() {
        // Arrange
        givenBookingsPersist();
		when(tutorService.getPublishedByIdForBooking(TUTOR_ID)).thenReturn(tutor());

        // Act
        final ReservationRejectedException rejected = assertThrows(
                TutorLanguageNotOfferedException.class,
                () -> reservationService.createReservation(TUTOR_ID, student(), Language.FR,
                        MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.LANGUAGE_NOT_OFFERED, rejected.getRejection());
        assertEquals(Language.FR, ((TutorLanguageNotOfferedException) rejected).getLanguage());
    }

    /**
     * A class that ends at 00:00 has its end on the day after its start. The
     * grid builder used to read that as minute 0 and never paint the last
     * block, leaving 23:30-00:00 bookable again even though it was taken.
     */
    @Test
    void aReservationEndingAtMidnightMarksItsLastBlockBusy() {
        // Arrange
        final OffsetDateTime start = atTutorZone(2026, 9, 14, 23, 0);
        final OffsetDateTime end = atTutorZone(2026, 9, 15, 0, 0);
        when(reservationDao.findActiveByTutorBetween(any(Tutor.class), any(), any()))
                .thenReturn(List.of(reservation(start, end)));

        // Act
        final WeeklyGrid grid = reservationService.getBookedGrid(tutor(), TUTOR_ZONE, LocalDate.of(2026, 9, 14));

        // Assert
        // Monday = row 0; slot 46 = 23:00-23:30, slot 47 = 23:30-00:00.
        assertTrue(grid.getCells()[0][46], "23:00-23:30 must be busy");
        assertTrue(grid.getCells()[0][47], "23:30-00:00 must be busy");
    }

    /** The same taken hour, painted where a viewer in Madrid sees it: four hours later, on their clock. */
    @Test
    void theBookedGridIsPaintedInTheViewersZone() {
        // Arrange
        final OffsetDateTime start = atTutorZone(2026, 9, 14, 9, 0);
        when(reservationDao.findActiveByTutorBetween(any(Tutor.class), any(), any()))
                .thenReturn(List.of(reservation(start, start.plusHours(1))));

        // Act
        final WeeklyGrid grid = reservationService.getBookedGrid(tutor(), MADRID, LocalDate.of(2026, 9, 14));

        // Assert
        // In September Madrid is UTC+2 and Buenos Aires UTC-3: 09:00 there is 14:00 here (slots 28 and 29).
        assertTrue(grid.getCells()[0][28]);
        assertTrue(grid.getCells()[0][29]);
        assertFalse(grid.getCells()[0][18], "09:00 on the viewer's clock is not the booked hour");
    }

    /** The calendar opens on the week of the tutor's first teaching day from the earliest bookable date. */
    @Test
    void theBookingCalendarStartsOnFirstAvailableWeek() {
        // Arrange
        final Tutor tutor = tutor(); // teaches only on Mondays
        when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(TUTOR_AVAILABILITY);
        final LocalDate expectedMonday = LocalDate.now(MADRID)
                .plusDays(tutor.getMinAdvanceDays())
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        when(reservationDao.findActiveByTutorBetween(any(Tutor.class), any(), any()))
                .thenReturn(Collections.emptyList());
        when(recurringReservationService.getRecurringBookedGrid(any(Tutor.class), any(), any()))
                .thenReturn(new WeeklyGrid(MADRID, expectedMonday));
        when(recurringReservationService.getEffectiveRecurringBookedGrid(any(Tutor.class), any(), any()))
                .thenReturn(new WeeklyGrid(MADRID, expectedMonday));

        // Act
        final BookingCalendarDTO calendar = reservationService.getBookingCalendar(tutor, MADRID, null);

        // Assert
        assertEquals(expectedMonday, calendar.getCurrentWeek());
        assertEquals(expectedMonday, calendar.getAvailability().getFirstDay());
        assertEquals(expectedMonday, calendar.getBooked().getFirstDay());
    }

    @Test
    void getBookingCalendarWithRequestedWeekNavigatesToRequestedMonday() {
        // Arrange
        when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(TUTOR_AVAILABILITY);
        when(reservationDao.findActiveByTutorBetween(any(Tutor.class), any(), any()))
                .thenReturn(Collections.emptyList());
        final LocalDate today = LocalDate.now(MADRID);
        final LocalDate minBookingDate = today.plusDays(tutor().getMinAdvanceDays());
        final LocalDate firstMonday = minBookingDate.minusDays(minBookingDate.getDayOfWeek().getValue() - 1);
        final LocalDate requestedMonday = firstMonday.plusWeeks(2);
        when(recurringReservationService.getRecurringBookedGrid(any(Tutor.class), any(), any()))
                .thenReturn(new WeeklyGrid(MADRID, requestedMonday));
        when(recurringReservationService.getEffectiveRecurringBookedGrid(any(Tutor.class), any(), any()))
                .thenReturn(new WeeklyGrid(MADRID, requestedMonday));

        // Act
        final BookingCalendarDTO calendar = reservationService.getBookingCalendar(tutor(), MADRID, requestedMonday);

        // Assert
        assertEquals(requestedMonday, calendar.getCurrentWeek());
        assertEquals(requestedMonday.minusWeeks(1), calendar.getPrevWeek());
        assertEquals(requestedMonday.plusWeeks(1), calendar.getNextWeek());
        assertTrue(calendar.hasPrevWeek());
        assertTrue(calendar.hasNextWeek());
    }

    @Test
    void whenNoWeeksAreAvailableTheCalendarShowsEmptyFirstWeek() {
        // Arrange
        final Tutor noAvailTutor = Tutor.builder(TUTOR_ID)
                .published(true)
                .user(new User(TUTOR_ID, TUTOR_EMAIL, null, "Bruno Díaz", null, AppLocale.ES, TUTOR_ZONE,
                        OffsetDateTime.now(), true))
                .build();
        when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(Collections.emptyList());
        final LocalDate today = LocalDate.now(MADRID);
        final LocalDate minBookingDate = today.plusDays(noAvailTutor.getMinAdvanceDays());
        final LocalDate firstValidWeekMonday = minBookingDate.minusDays(minBookingDate.getDayOfWeek().getValue() - 1);
        when(reservationDao.findActiveByTutorBetween(any(Tutor.class), any(), any()))
                .thenReturn(Collections.emptyList());
        when(recurringReservationService.getRecurringBookedGrid(any(Tutor.class), any(), any()))
                .thenReturn(new WeeklyGrid(MADRID, firstValidWeekMonday));
        when(recurringReservationService.getEffectiveRecurringBookedGrid(any(Tutor.class), any(), any()))
                .thenReturn(new WeeklyGrid(MADRID, firstValidWeekMonday));

        // Act
        final BookingCalendarDTO calendar = reservationService.getBookingCalendar(noAvailTutor, MADRID, null);

        // Assert
        assertEquals(firstValidWeekMonday, calendar.getCurrentWeek());
        assertFalse(calendar.hasPrevWeek());
        assertFalse(calendar.hasNextWeek());
    }

    @Test
    void aSpanBeforeMinAdvanceDaysIsRefused() {
        // Arrange
        final LocalDate tooSoonMonday = LocalDate.now(TUTOR_ZONE).plusDays(1)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        final long daysUntilMonday = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(TUTOR_ZONE), tooSoonMonday);
        final Tutor customTutorRef = Tutor.builder(TUTOR_ID).published(true).build();
        final Tutor customTutor = Tutor.builder(TUTOR_ID)
                .published(true)
                .user(new User(TUTOR_ID, TUTOR_EMAIL, null, "Bruno Díaz", null, AppLocale.ES, TUTOR_ZONE,
                        OffsetDateTime.now(), true))
                .languages(Collections.singletonList(new TutorLanguage(
                        1L, customTutorRef, Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2,
                        new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY)))
                .minAdvanceDays((int) daysUntilMonday + 2)
                .maxAdvanceDays(60)
                .build();
        final OffsetDateTime startAt = ZonedDateTime.of(tooSoonMonday, LocalTime.of(9, 0), TUTOR_ZONE).toOffsetDateTime();

		when(tutorService.getPublishedByIdForBooking(TUTOR_ID)).thenReturn(customTutor);
		lenient().when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(
				Collections.singletonList(new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0))));

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideBookingWindowException.class,
                () -> reservationService.createReservation(TUTOR_ID, student(), Language.EN,
                        startAt, startAt.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.BOOKING_WINDOW_EXCEEDED, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    private static final List<WeeklyTimeRange> MONDAY_AGENDA_UNTIL_ONE_O_CLOCK = Collections.singletonList(
            new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(13, 0)));

    /** A tutor whose window is wide enough for NEAR_MONDAY; its agenda is MONDAY_AGENDA_UNTIL_ONE_O_CLOCK. */
    private static Tutor tutorWithAWideBookingWindow() {
        return Tutor.builder(TUTOR_ID)
                .published(true)
                .user(new User(TUTOR_ID, TUTOR_EMAIL, null, "Bruno Díaz", null, AppLocale.ES, TUTOR_ZONE,
                        OffsetDateTime.now(), true))
                .languages(Collections.singletonList(new TutorLanguage(
                        1L, Tutor.builder(TUTOR_ID).published(true).build(), Language.EN, ProficiencyLevel.A1,
                        ProficiencyLevel.C2, new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY)))
                .minAdvanceDays(1)
                .maxAdvanceDays(60)
                .build();
    }

    @Test
    void aSpanLongerThanTheMaximumDurationIsRefused() {
        // Arrange
        when(tutorService.getPublishedByIdForBooking(TUTOR_ID)).thenReturn(tutorWithAWideBookingWindow());
        when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(MONDAY_AGENDA_UNTIL_ONE_O_CLOCK);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationTooLongException.class,
                () -> reservationService.createReservation(TUTOR_ID, student(), Language.EN,
                        NEAR_MONDAY_MORNING, NEAR_MONDAY_MORNING.plusHours(3).plusMinutes(30)));

        // Assert
        assertEquals(ReservationRejection.MAX_DURATION_EXCEEDED, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void aSpanOfExactlyTheMaximumDurationIsAccepted() {
        // Arrange
        givenBookingsPersist();
        when(tutorService.getPublishedByIdForBooking(TUTOR_ID)).thenReturn(tutorWithAWideBookingWindow());
        when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(MONDAY_AGENDA_UNTIL_ONE_O_CLOCK);
        when(reservationDao.hasOverlappingReservation(any(Tutor.class), any(), any())).thenReturn(false);

        // Act
        final Reservation reservation = reservationService.createReservation(TUTOR_ID, student(), Language.EN,
                NEAR_MONDAY_MORNING, NEAR_MONDAY_MORNING.plusHours(Reservation.MAX_DURATION_HOURS));

        // Assert
        assertEquals(RESERVATION_ID, reservation.getReservationId());
    }

    /**
     * The window is read on the tutor's clock: the same instant written with an offset on the
     * other side of the date line falls on another calendar day, and must not change the verdict.
     */
    @Test
    void theBookingWindowIsReadOnTheTutorsClockNotTheRequestsOffset() {
        // Arrange
        final ZoneId tutorZone = ZoneId.of("Etc/GMT+12");
        final ZoneId kiritimati = ZoneId.of("Pacific/Kiritimati");
        final Tutor tutor = Tutor.builder(TUTOR_ID)
                .published(true)
                .user(new User(TUTOR_ID, TUTOR_EMAIL, null, "Bruno Díaz", null, AppLocale.ES, tutorZone,
                        OffsetDateTime.now(), true))
                .languages(Collections.singletonList(new TutorLanguage(
                        1L, Tutor.builder(TUTOR_ID).published(true).build(), Language.EN, ProficiencyLevel.A1,
                        ProficiencyLevel.C2, new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY)))
                .minAdvanceDays(1)
                .maxAdvanceDays(1)
                .build();
        final LocalDate tomorrowForTutor = LocalDate.now(tutorZone).plusDays(1);
        final OffsetDateTime start = ZonedDateTime.of(tomorrowForTutor, LocalTime.of(10, 0), tutorZone)
                .withZoneSameInstant(kiritimati).toOffsetDateTime();
        givenBookingsPersist();
        when(tutorService.getPublishedByIdForBooking(TUTOR_ID)).thenReturn(tutor);
        when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(Arrays.asList(
                new WeeklyTimeRange((short) 0, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                new WeeklyTimeRange((short) 1, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                new WeeklyTimeRange((short) 2, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                new WeeklyTimeRange((short) 3, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                new WeeklyTimeRange((short) 4, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                new WeeklyTimeRange((short) 5, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                new WeeklyTimeRange((short) 6, LocalTime.of(9, 0), LocalTime.of(12, 0))));
        when(reservationDao.hasOverlappingReservation(any(Tutor.class), any(), any())).thenReturn(false);

        // Act
        final Reservation reservation = reservationService.createReservation(TUTOR_ID, student(), Language.EN,
                start, start.plusHours(1));

        // Assert
        assertEquals(RESERVATION_ID, reservation.getReservationId());
    }

    private static Reservation reservation(final OffsetDateTime start, final OffsetDateTime end) {
        return new Reservation(1L, tutor(), student(), Language.EN, start, end, ReservationState.PENDING,
                new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now());
    }

    @Test
    void cancelByTheTutorThrowsWhenTheClassAlreadyEnded() {
        // Arrange
        final Reservation past = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(past));

        // Act
        final ReservationAlreadyPastException thrown = assertThrows(ReservationAlreadyPastException.class,
                () -> reservationService.cancel(RESERVATION_ID, tutor().getUser()));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    /**
     * A PENDING request was never confirmed, so there is no class record to
     * protect: the tutor must always be able to clear a stale request from
     * their list, whether or not its scheduled time has already passed.
     */
    @Test
    void cancelByTheTutorSucceedsForAPendingRequestEvenIfItsTimeAlreadyPassed() {
        // Arrange
        final Reservation pastPending = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.PENDING);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(pastPending));

        // Act
        final Reservation cancelled = reservationService.cancel(RESERVATION_ID, tutor().getUser());

        // Assert
        assertEquals(RESERVATION_ID, cancelled.getReservationId());
    }

    @Test
    void cancelAllByTutorReturnsTheCancelledReservations() {
        // Arrange
        final Reservation pending = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.PENDING);
        final Reservation confirmed = reservationEnding(OffsetDateTime.now().plusHours(5), ReservationState.CONFIRMED);

        // Act
        final List<Reservation> cancelled = reservationService.cancelAllByTutor(List.of(pending, confirmed));

        // Assert
        assertEquals(List.of(pending, confirmed), cancelled);
    }

    @Test
    void cancelAllByTutorThrowsWhenAConfirmedClassAlreadyEnded() {
        // Arrange
        final Reservation upcoming = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.CONFIRMED);
        final Reservation past = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.CONFIRMED);

        // Act
        final ReservationAlreadyPastException thrown = assertThrows(ReservationAlreadyPastException.class,
                () -> reservationService.cancelAllByTutor(List.of(upcoming, past)));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    /** A deleted tutor's confirmed class still to come is cancelled, not refused as an already past one. */
    @Test
    void removeAllOfTutorCancelsTheClassesStillToCome() {
        // Arrange
        final Reservation pending = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.PENDING);
        final Reservation confirmed = reservationEnding(OffsetDateTime.now().plusDays(3), ReservationState.CONFIRMED);
        when(reservationDao.findActiveByTutorBetween(eq(tutor()), any(OffsetDateTime.class), eq(null)))
                .thenReturn(List.of(pending, confirmed));

        // Act
        final List<Reservation> cancelled = reservationService.removeAllOfTutor(tutor());

        // Assert
        assertEquals(List.of(pending, confirmed), cancelled);
    }

    @Test
    void cancelByTheStudentThrowsWhenTheClassAlreadyEnded() {
        // Arrange
        final Reservation past = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(past));

        // Act
        final ReservationAlreadyPastException thrown = assertThrows(ReservationAlreadyPastException.class,
                () -> reservationService.cancel(RESERVATION_ID, student()));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    /**
     * Same reasoning as cancelByTheTutorSucceedsForAPendingRequestEvenIfItsTimeAlreadyPassed:
     * the student's own cancel action is offered on a PENDING row too (it only gates on time,
     * not on state), so this guard has to be scoped the same way on the student's side.
     */
    @Test
    void cancelByTheStudentSucceedsForAPendingRequestEvenIfItsTimeAlreadyPassed() {
        // Arrange
        final Reservation pastPending = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.PENDING);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(pastPending));

        // Act
        final Reservation cancelled = reservationService.cancel(RESERVATION_ID, student());

        // Assert
        assertEquals(RESERVATION_ID, cancelled.getReservationId());
    }

    @Test
    void cancelByTheTutorSucceedsForAConfirmedClassThatHasNotHappenedYet() {
        // Arrange
        final Reservation future = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(future));

        // Act
        final Reservation cancelled = reservationService.cancel(RESERVATION_ID, tutor().getUser());

        // Assert
        assertEquals(RESERVATION_ID, cancelled.getReservationId());
    }

    @Test
    void cancelByTheStudentOfAConfirmedFutureClassSucceeds() {
        // Arrange
        final Reservation future = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(future));

        // Act
        final Reservation cancelled = reservationService.cancel(RESERVATION_ID, student());

        // Assert
        assertEquals(RESERVATION_ID, cancelled.getReservationId());
    }

    /**
     * Between this method's read (getById) and its write (confirm), a
     * concurrent actor — the tutor's own cancel, or the stale-PENDING sweep —
     * can remove or change the row. The DAO's row count is how the service
     * finds out its write never actually happened, instead of sending a
     * confirmation email and recording a class for a reservation that is
     * already gone.
     */
    @Test
    void updateThrowsWhenTheRowIsNoLongerPendingAtConfirmTime() {
        // Arrange
        final Reservation pending = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.PENDING);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(pending));
        when(reservationDao.confirm(pending)).thenReturn(0);

        // Act
        final ReservationNotFoundException thrown = assertThrows(ReservationNotFoundException.class,
                () -> reservationService.update(RESERVATION_ID, ReservationUpdateDTO.of(ReservationState.CONFIRMED, false, null)));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    @Test
    void updateThrowsWhenTheReservationDoesNotExist() {
        // Arrange
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.empty());

        // Act
        final ReservationNotFoundException thrown = assertThrows(ReservationNotFoundException.class,
                () -> reservationService.update(RESERVATION_ID,
                        ReservationUpdateDTO.of(null, true, "https://meet.google.com/xyz-abcd-efg")));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    /**
     * The first Monday of the default booking window (tomorrow to 30 days ahead), on the tutor's
     * clock: it is always inside the first seven days of the window, and so is the next one inside
     * the window.
     */
    private static final LocalDate SLOTS_MONDAY = LocalDate.now(TUTOR_ZONE).plusDays(1)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

    /** Monday 09:00 on the tutor's clock: block 18 of the grid's first row. */
    private static final int NINE_O_CLOCK_BLOCK = 18;

    private static OffsetDateTime onSlotsMonday(final int weeksLater, final int hour, final int minute) {
        return ZonedDateTime.of(SLOTS_MONDAY.plusWeeks(weeksLater), LocalTime.of(hour, minute), TUTOR_ZONE)
                .toOffsetDateTime();
    }

    /** The agenda (Monday 09:00-10:00 and 14:00-15:00) with nothing booked unless the test says so. */
    private void givenAgendaWithoutClasses() {
        when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(TUTOR_AVAILABILITY);
        lenient().when(reservationDao.findActiveByTutorBetween(any(Tutor.class), any(), any()))
                .thenReturn(Collections.emptyList());
        lenient().when(recurringReservationService.getEffectiveRecurringBookedGrid(any(Tutor.class), any(), any()))
                .thenReturn(new WeeklyGrid(TUTOR_ZONE, SLOTS_MONDAY));
    }

    private static List<Instant> startsOf(final List<SlotDTO> slots) {
        return slots.stream().map(slot -> slot.getStart().toInstant()).collect(Collectors.toList());
    }

    private static List<Instant> instants(final OffsetDateTime... starts) {
        return Arrays.stream(starts).map(OffsetDateTime::toInstant).collect(Collectors.toList());
    }

    /** Every 30' block of the agenda that day, in order, and all of them free. */
    @Test
    void theSlotsAreTheAgendasBlocksInOrder() {
        // Arrange
        givenAgendaWithoutClasses();

        // Act
        final List<SlotDTO> slots = reservationService.getSlots(tutor(), onSlotsMonday(0, 0, 0), onSlotsMonday(0, 23, 0));

        // Assert
        assertEquals(instants(onSlotsMonday(0, 9, 0), onSlotsMonday(0, 9, 30),
                onSlotsMonday(0, 14, 0), onSlotsMonday(0, 14, 30)), startsOf(slots));
        assertTrue(slots.stream().allMatch(SlotDTO::isAvailable));
        assertEquals(onSlotsMonday(0, 9, 30).toInstant(), slots.get(0).getEnd().toInstant());
    }

    /**
     * Seven days from a Monday at 09:30 end the next Monday at 09:30: that is an eighth date, and its
     * 09:00 block is in the range. The 09:00 block of the first Monday is not.
     */
    @Test
    void aRangeStartingMidDayReachesTheBlocksOfItsEighthDate() {
        // Arrange
        givenAgendaWithoutClasses();

        // Act
        final List<SlotDTO> slots = reservationService.getSlots(tutor(), onSlotsMonday(0, 9, 30), null);

        // Assert
        assertEquals(instants(onSlotsMonday(0, 9, 30), onSlotsMonday(0, 14, 0), onSlotsMonday(0, 14, 30),
                onSlotsMonday(1, 9, 0)), startsOf(slots));
    }

    /** Without a range, the first seven days of the booking window: only one Monday fits. */
    @Test
    void withoutARangeTheSlotsAreTheFirstWeekOfTheBookingWindow() {
        // Arrange
        givenAgendaWithoutClasses();

        // Act
        final List<SlotDTO> slots = reservationService.getSlots(tutor(), null, null);

        // Assert
        assertEquals(instants(onSlotsMonday(0, 9, 0), onSlotsMonday(0, 9, 30),
                onSlotsMonday(0, 14, 0), onSlotsMonday(0, 14, 30)), startsOf(slots));
    }

    /** The agenda goes on after the window closes (30 days ahead), but nothing there is offered. */
    @Test
    void nothingBeyondTheBookingWindowIsOffered() {
        // Arrange
        when(tutorService.getCurrentAvailability(TUTOR_ID)).thenReturn(TUTOR_AVAILABILITY);
        final OffsetDateTime from = onSlotsMonday(10, 0, 0);

        // Act
        final List<SlotDTO> slots = reservationService.getSlots(tutor(), from, from.plusDays(1));

        // Assert
        assertTrue(slots.isEmpty());
    }

    @Test
    void aBlockTakenByAClassIsOfferedAsUnavailable() {
        // Arrange
        givenAgendaWithoutClasses();
        when(reservationDao.findActiveByTutorBetween(any(Tutor.class), any(), any()))
                .thenReturn(List.of(reservation(onSlotsMonday(0, 9, 0), onSlotsMonday(0, 9, 30))));

        // Act
        final List<SlotDTO> slots = reservationService.getSlots(tutor(), onSlotsMonday(0, 0, 0), onSlotsMonday(0, 23, 0));

        // Assert
        assertEquals(List.of(false, true, true, true),
                slots.stream().map(SlotDTO::isAvailable).collect(Collectors.toList()));
    }

    @Test
    void aBlockTakenByAWeeklyClassIsOfferedAsUnavailable() {
        // Arrange
        givenAgendaWithoutClasses();
        final WeeklyGrid recurring = new WeeklyGrid(TUTOR_ZONE, SLOTS_MONDAY);
        recurring.getCells()[MONDAY][NINE_O_CLOCK_BLOCK] = true;
        when(recurringReservationService.getEffectiveRecurringBookedGrid(any(Tutor.class), any(), any()))
                .thenReturn(recurring);

        // Act
        final List<SlotDTO> slots = reservationService.getSlots(tutor(), onSlotsMonday(0, 0, 0), onSlotsMonday(0, 23, 0));

        // Assert
        assertEquals(List.of(false, true, true, true),
                slots.stream().map(SlotDTO::isAvailable).collect(Collectors.toList()));
    }

    @Test
    void updateReturnsTheStoredReservationAfterConfirming() {
        // Arrange
        final OffsetDateTime timeEnd = OffsetDateTime.now().plusHours(2);
        final Reservation pending = reservationEnding(timeEnd, ReservationState.PENDING);
        final Reservation confirmed = reservationEnding(timeEnd, ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(pending), Optional.of(confirmed));
        when(reservationDao.confirm(pending)).thenReturn(1);

        // Act
        final Reservation result = reservationService.update(RESERVATION_ID,
                ReservationUpdateDTO.of(ReservationState.CONFIRMED, false, null));

        // Assert
        assertEquals(RESERVATION_ID, result.getReservationId());
        assertEquals(ReservationState.CONFIRMED, result.getState());
    }

    @ParameterizedTest
    @EnumSource(value = ReservationState.class, names = "CONFIRMED", mode = EnumSource.Mode.EXCLUDE)
    void updateToAnyStatusOtherThanConfirmedIsRefused(final ReservationState target) {
        // Arrange
        final Reservation pending = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.PENDING);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(pending));

        // Act
        final InvalidReservationTransitionException thrown = assertThrows(InvalidReservationTransitionException.class,
                () -> reservationService.update(RESERVATION_ID, ReservationUpdateDTO.of(target, false, null)));

        // Assert
        assertEquals(target, thrown.getTarget());
        assertEquals(RESERVATION_ID, thrown.getId());
    }

    @Test
    void updateConfirmingAPendingReservationThatAlreadyStartedIsRefused() {
        // Arrange
        final Reservation started = reservationEnding(OffsetDateTime.now().plusMinutes(59), ReservationState.PENDING);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(started));

        // Act
        final ReservationAlreadyPastException thrown = assertThrows(ReservationAlreadyPastException.class,
                () -> reservationService.update(RESERVATION_ID, ReservationUpdateDTO.of(ReservationState.CONFIRMED, false, null)));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    @Test
    void updateConfirmingAnAlreadyConfirmedReservationIsANoOp() {
        // Arrange
        final Reservation confirmed = reservationEnding(OffsetDateTime.now().minusMinutes(30), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(confirmed));

        // Act
        final Reservation result = reservationService.update(RESERVATION_ID,
                ReservationUpdateDTO.of(ReservationState.CONFIRMED, false, null));

        // Assert
        assertEquals(RESERVATION_ID, result.getReservationId());
    }
}
