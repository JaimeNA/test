package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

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
import ar.edu.itba.paw.model.dto.BookingCalendarDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationRejection;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyGrid;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationInThePastException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideBookingWindowException;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.anyString;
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

	private static Tutor tutor() {
		return Tutor.builder(TUTOR_ID)
			.published(true)
			.user(new User(TUTOR_ID, TUTOR_EMAIL, null, "Bruno Díaz", null, AppLocale.ES, TUTOR_ZONE,
					OffsetDateTime.now(), true))
			.languages(Collections.singletonList(new TutorLanguage(
					1L, TUTOR_ID, Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2,
					new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY)))
			.availability(Arrays.asList(
					new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)),
					new WeeklyTimeRange(MONDAY, LocalTime.of(14, 0), LocalTime.of(15, 0))))
			.build();
	}

	private static User student() {
		return new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, AppLocale.ES, TUTOR_ZONE,
			OffsetDateTime.now(), true);
	}

	private static Reservation persisted() {
	return new Reservation(RESERVATION_ID, tutor(), student(), Language.EN, null,
			OffsetDateTime.now(), OffsetDateTime.now(), ReservationState.PENDING,
			new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now(), null);
	}

	private static Reservation reservationEnding(final OffsetDateTime timeEnd, final ReservationState state) {
	return new Reservation(RESERVATION_ID, tutor(), student(), Language.EN, null,
			timeEnd.minusHours(1), timeEnd, state,
			new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now(), null);
	}

	/**
	 * Every case reaches the tutor lookup, but only the ones that get past the
	 * agenda check touch the DAO or the collaborators behind it.
	 */
	private void givenTutorWithGapInAgenda() {
		when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(tutor());
		lenient().when(userService.findById(STUDENT_ID))
				.thenReturn(Optional.of(new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, AppLocale.ES,
						User.DEFAULT_TIMEZONE, OffsetDateTime.now(), true)));
		lenient().when(reservationDao.create(any(Tutor.class), any(User.class), any(), any(), any(), any(), any(), anyString()))
				.thenReturn(persisted());
		lenient().when(recurringReservationService.hasOverlappingRecurringReservationOnDate(anyLong(), any(), anyShort(), any(), any()))
				.thenReturn(false);
	}

    private Reservation book(final OffsetDateTime start, final OffsetDateTime end) {
        return reservationService.createReservation(TUTOR_ID, STUDENT_ID, Language.EN, start, end);
    }

    @Test
    void bookingOneContinuousBlockOfTheAgendaSucceeds() {
        // Arrange
        givenTutorWithGapInAgenda();
        when(reservationDao.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(false);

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
        givenTutorWithGapInAgenda();
        when(reservationDao.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(false);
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
        givenTutorWithGapInAgenda();

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideBookingWindowException.class,
                () -> book(MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.BOOKING_WINDOW_EXCEEDED, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    /**
     * Uses NEAR_MONDAY_MORNING (see Task 2's fixture), not the far-future
     * one: this must fail on the pending-cap gate, which sits before the
     * window gate, so the date has to be inside the window or it would be
     * ambiguous which gate actually fired.
     */
    @Test
    void aStudentWithTooManyPendingRequestsIsRefused() {
        // Arrange
        givenTutorWithGapInAgenda();
        when(reservationDao.countPendingByTutorAndStudent(TUTOR_ID, STUDENT_ID))
                .thenReturn(ReservationService.MAX_PENDING_PER_STUDENT_TUTOR);

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationTooManyPendingRequestsException.class,
                () -> book(NEAR_MONDAY_MORNING, NEAR_MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.TOO_MANY_PENDING_REQUESTS, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    /**
     * Behavior only: the exact cutoff instant is an implementation detail,
     * so this checks that the service returns whatever the DAO reports, not
     * what argument it was called with (no Mockito.verify/captor).
     */
    @Test
    void expireStalePendingReservationsReturnsWhatTheDaoDeleted() {
        // Arrange
        when(reservationDao.expireStalePendingReservations(any())).thenReturn(4);

        // Act
        final int expired = reservationService.expireStalePendingReservations();

        // Assert
        assertEquals(4, expired);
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
        givenTutorWithGapInAgenda();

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
        givenTutorWithGapInAgenda();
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
        givenTutorWithGapInAgenda();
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
        givenTutorWithGapInAgenda();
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
        givenTutorWithGapInAgenda();
        when(reservationDao.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(true);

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
        givenTutorWithGapInAgenda();
        when(reservationDao.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(false);
        when(recurringReservationService.hasOverlappingRecurringReservationOnDate(anyLong(), any(), anyShort(), any(), any()))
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
        givenTutorWithGapInAgenda();

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationSelfBookingException.class,
                () -> reservationService.createReservation(TUTOR_ID, TUTOR_ID, Language.EN,
                        MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.SELF_BOOKING, rejected.getRejection());
    }

    @Test
    void aSpanThatStartsInThePastIsRefused() {
        // Arrange
        givenTutorWithGapInAgenda();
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
        givenTutorWithGapInAgenda();

        // Act
        final ReservationRejectedException rejected = assertThrows(
                TutorLanguageNotOfferedException.class,
                () -> reservationService.createReservation(TUTOR_ID, STUDENT_ID, Language.FR,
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
        when(reservationDao.findActiveByTutorIdBetween(anyLong(), any(), any()))
                .thenReturn(List.of(reservation(start, end)));

        // Act
        final WeeklyGrid grid = reservationService.getBookedGrid(TUTOR_ID, TUTOR_ZONE, LocalDate.of(2026, 9, 14));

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
        when(reservationDao.findActiveByTutorIdBetween(anyLong(), any(), any()))
                .thenReturn(List.of(reservation(start, start.plusHours(1))));

        // Act
        final WeeklyGrid grid = reservationService.getBookedGrid(TUTOR_ID, MADRID, LocalDate.of(2026, 9, 14));

        // Assert
        // In September Madrid is UTC+2 and Buenos Aires UTC-3: 09:00 there is 14:00 here (slots 28 and 29).
        assertTrue(grid.getCells()[0][28]);
        assertTrue(grid.getCells()[0][29]);
        assertFalse(grid.getCells()[0][18], "09:00 on the viewer's clock is not the booked hour");
    }

    /** Nothing of today is offered: both grids start on the viewer's tomorrow, not the tutor's. */
    @Test
    void theBookingCalendarStartsOnFirstAvailableWeek() {
        // Arrange
        final Tutor tutor = tutor();
        when(tutorService.getVisibleById(TUTOR_ID, STUDENT_ID)).thenReturn(tutor);
        when(reservationDao.findActiveByTutorIdBetween(anyLong(), any(), any()))
                .thenReturn(Collections.emptyList());
        final LocalDate today = LocalDate.now(MADRID);
        final LocalDate minBookingDate = today.plusDays(tutor.getMinAdvanceDays());
        final LocalDate maxBookingDate = today.plusDays(tutor.getMaxAdvanceDays());
        final LocalDate firstValidWeekMonday = minBookingDate.minusDays(minBookingDate.getDayOfWeek().getValue() - 1);
        final LocalDate lastValidWeekMonday = maxBookingDate.minusDays(maxBookingDate.getDayOfWeek().getValue() - 1);

        LocalDate expectedMonday = null;
        for (LocalDate w = firstValidWeekMonday; !w.isAfter(lastValidWeekMonday); w = w.plusWeeks(1)) {
            final WeeklyGrid g = tutor.agendaFor(MADRID, w, minBookingDate, maxBookingDate);
            boolean hasSlot = false;
            for (int d = 0; d < 7; d++) {
                for (int s = 0; s < Tutor.SLOTS_PER_DAY; s++) {
                    if (g.getCells()[d][s]) {
                        hasSlot = true;
                        break;
                    }
                }
                if (hasSlot) break;
            }
            if (hasSlot) {
                expectedMonday = w;
                break;
            }
        }
        if (expectedMonday == null) {
            expectedMonday = firstValidWeekMonday;
        }

        when(recurringReservationService.getRecurringBookedGrid(anyLong(), any(), any()))
                .thenAnswer(inv -> new WeeklyGrid(inv.getArgument(1), inv.getArgument(2)));
        when(recurringReservationService.getEffectiveRecurringBookedGrid(anyLong(), any(), any()))
                .thenAnswer(inv -> new WeeklyGrid(inv.getArgument(1), inv.getArgument(2)));

        // Act
        final BookingCalendarDTO calendar = reservationService.getBookingCalendar(TUTOR_ID, STUDENT_ID, MADRID);

        // Assert
        assertEquals(expectedMonday, calendar.getAvailability().getFirstDay());
        assertEquals(expectedMonday, calendar.getBooked().getFirstDay());
        assertEquals(expectedMonday, calendar.getRecurringBooked().getFirstDay());
        assertEquals(expectedMonday, calendar.getEffectiveRecurringBooked().getFirstDay());
        assertEquals(expectedMonday, calendar.getCurrentWeek());
    }

    @Test
    void getBookingCalendarWithRequestedWeekNavigatesToRequestedMonday() {
        // Arrange
        when(tutorService.getVisibleById(TUTOR_ID, STUDENT_ID)).thenReturn(tutor());
        when(reservationDao.findActiveByTutorIdBetween(anyLong(), any(), any()))
                .thenReturn(Collections.emptyList());
        final LocalDate today = LocalDate.now(MADRID);
        final LocalDate minBookingDate = today.plusDays(tutor().getMinAdvanceDays());
        final LocalDate firstMonday = minBookingDate.minusDays(minBookingDate.getDayOfWeek().getValue() - 1);
        final LocalDate requestedMonday = firstMonday.plusWeeks(2);
        when(recurringReservationService.getRecurringBookedGrid(anyLong(), any(), any()))
                .thenAnswer(inv -> new WeeklyGrid(inv.getArgument(1), inv.getArgument(2)));
        when(recurringReservationService.getEffectiveRecurringBookedGrid(anyLong(), any(), any()))
                .thenAnswer(inv -> new WeeklyGrid(inv.getArgument(1), inv.getArgument(2)));

        // Act
        final BookingCalendarDTO calendar = reservationService.getBookingCalendar(TUTOR_ID, STUDENT_ID, MADRID, requestedMonday);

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
                .availability(Collections.emptyList())
                .build();
        when(tutorService.getVisibleById(TUTOR_ID, STUDENT_ID)).thenReturn(noAvailTutor);
        final LocalDate today = LocalDate.now(MADRID);
        final LocalDate minBookingDate = today.plusDays(noAvailTutor.getMinAdvanceDays());
        final LocalDate firstValidWeekMonday = minBookingDate.minusDays(minBookingDate.getDayOfWeek().getValue() - 1);
        when(reservationDao.findActiveByTutorIdBetween(anyLong(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(recurringReservationService.getRecurringBookedGrid(anyLong(), any(), any()))
                .thenAnswer(inv -> new WeeklyGrid(inv.getArgument(1), inv.getArgument(2)));
        when(recurringReservationService.getEffectiveRecurringBookedGrid(anyLong(), any(), any()))
                .thenAnswer(inv -> new WeeklyGrid(inv.getArgument(1), inv.getArgument(2)));

        // Act
        final BookingCalendarDTO calendar = reservationService.getBookingCalendar(TUTOR_ID, STUDENT_ID, MADRID);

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
        final Tutor customTutor = Tutor.builder(TUTOR_ID)
                .published(true)
                .user(new User(TUTOR_ID, TUTOR_EMAIL, null, "Bruno Díaz", null, AppLocale.ES, TUTOR_ZONE,
                        OffsetDateTime.now(), true))
                .languages(Collections.singletonList(new TutorLanguage(
                        1L, TUTOR_ID, Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2,
                        new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY)))
                .availability(Collections.singletonList(
                        new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0))))
                .minAdvanceDays((int) daysUntilMonday + 2)
                .maxAdvanceDays(60)
                .build();
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(customTutor);
        final OffsetDateTime startAt = ZonedDateTime.of(tooSoonMonday, LocalTime.of(9, 0), TUTOR_ZONE).toOffsetDateTime();

        // Act
        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideBookingWindowException.class,
                () -> book(startAt, startAt.plusHours(1)));

        // Assert
        assertEquals(ReservationRejection.BOOKING_WINDOW_EXCEEDED, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    private static Reservation reservation(final OffsetDateTime start, final OffsetDateTime end) {
        return new Reservation(1L, tutor(), student(), Language.EN, null, start, end, ReservationState.PENDING,
                new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now(), null);
    }

    @Test
    void cancelByTutorThrowsWhenTheClassAlreadyEnded() {
        // Arrange
        final Reservation past = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(past));

        // Act
        final ReservationAlreadyPastException thrown = assertThrows(ReservationAlreadyPastException.class,
                () -> reservationService.cancelByTutor(RESERVATION_ID));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    /**
     * A PENDING request was never confirmed, so there is no class record to
     * protect: the tutor must always be able to clear a stale request from
     * their list, whether or not its scheduled time has already passed.
     */
    @Test
    void cancelByTutorSucceedsForAPendingRequestEvenIfItsTimeAlreadyPassed() {
        // Arrange
        final Reservation pastPending = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.PENDING);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(pastPending));
        when(userService.findById(STUDENT_ID)).thenReturn(Optional.of(
                new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE, OffsetDateTime.now(), true)));
        when(tutorService.getById(TUTOR_ID)).thenReturn(tutor());

        // Act
        final Reservation cancelled = reservationService.cancelByTutor(RESERVATION_ID);

        // Assert
        assertEquals(RESERVATION_ID, cancelled.getReservationId());
    }

    @Test
    void cancelByStudentThrowsWhenTheClassAlreadyEnded() {
        // Arrange
        final Reservation past = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(past));

        // Act
        final ReservationAlreadyPastException thrown = assertThrows(ReservationAlreadyPastException.class,
                () -> reservationService.cancelByStudent(RESERVATION_ID));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    /**
     * Same reasoning as cancelByTutorSucceedsForAPendingRequestEvenIfItsTimeAlreadyPassed:
     * classesList.tag shows the student's own cancel action on a PENDING row
     * too (it only gates on time, not on state), so this guard has to be
     * scoped the same way on the student's side.
     */
    @Test
    void cancelByStudentSucceedsForAPendingRequestEvenIfItsTimeAlreadyPassed() {
        // Arrange
        final Reservation pastPending = reservationEnding(OffsetDateTime.now().minusMinutes(1), ReservationState.PENDING);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(pastPending));
        when(userService.findById(STUDENT_ID)).thenReturn(Optional.of(
                new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE, OffsetDateTime.now(), true)));
        when(tutorService.getById(TUTOR_ID)).thenReturn(tutor());

        // Act
        final Reservation cancelled = reservationService.cancelByStudent(RESERVATION_ID);

        // Assert
        assertEquals(RESERVATION_ID, cancelled.getReservationId());
    }

    @Test
    void cancelByTutorSucceedsForAConfirmedClassThatHasNotHappenedYet() {
        // Arrange
        final Reservation future = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.CONFIRMED);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(future));
        when(userService.findById(STUDENT_ID)).thenReturn(Optional.of(
                new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE, OffsetDateTime.now(), true)));
        when(tutorService.getById(TUTOR_ID)).thenReturn(tutor());

        // Act
        final Reservation cancelled = reservationService.cancelByTutor(RESERVATION_ID);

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
    void confirmReservationThrowsWhenTheRowIsNoLongerPendingAtConfirmTime() {
        // Arrange
        final Reservation pending = reservationEnding(OffsetDateTime.now().plusHours(2), ReservationState.PENDING);
        when(reservationDao.findById(RESERVATION_ID)).thenReturn(Optional.of(pending));
        when(reservationDao.confirm(RESERVATION_ID)).thenReturn(0);
        // Only reached if the 0-row confirm is NOT caught: proves the thrown
        // exception comes from that check, not from these being unstubbed.
        lenient().when(userService.findById(STUDENT_ID)).thenReturn(Optional.of(
                new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE, OffsetDateTime.now(), true)));
        lenient().when(tutorService.getById(TUTOR_ID)).thenReturn(tutor());

        // Act
        final ReservationNotFoundException thrown = assertThrows(ReservationNotFoundException.class,
                () -> reservationService.confirmReservation(RESERVATION_ID));

        // Assert
        assertEquals(RESERVATION_ID, thrown.getReservationId());
    }

    @Test
    void findActiveByTutorFromDelegatesToDao() {
        // Arrange
        final OffsetDateTime from = OffsetDateTime.now();
        final Reservation res = reservationEnding(from.plusHours(2), ReservationState.CONFIRMED);
        when(reservationDao.findActiveByTutorIdFrom(TUTOR_ID, from)).thenReturn(Collections.singletonList(res));

        // Act
        final List<Reservation> active = reservationService.findActiveByTutorFrom(TUTOR_ID, from);

        // Assert
        assertEquals(1, active.size());
        assertEquals(res, active.get(0));
    }
}
