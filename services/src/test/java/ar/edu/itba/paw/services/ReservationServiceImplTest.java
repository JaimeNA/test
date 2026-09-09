package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationRejection;
import ar.edu.itba.paw.model.TimeSlot;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationEmailIsTutorEmailException;
import ar.edu.itba.paw.model.exceptions.ReservationInThePastException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationRejectedException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.persistence.ReservationDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * The agenda of the tutor under test is Monday 09:00-10:00 and Monday
 * 14:00-15:00: two blocks with a gap between them, which is what makes the
 * difference between "book what I picked" and "book everything in between"
 * visible.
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

    // The Monday to come, read in the wall clock of the agenda: a span written
    // on it is always in the future, so what these tests exercise is the shape of
    // the span and not the day they happened to be written on.
    private static final OffsetDateTime AGENDA_MONDAY = ZonedDateTime.now(TimeSlot.AGENDA_ZONE)
            .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
            .truncatedTo(ChronoUnit.DAYS)
            .toOffsetDateTime();

    private static final OffsetDateTime MONDAY_MORNING = AGENDA_MONDAY.withHour(9);

    @Mock
    private ReservationDao reservationDao;

    @Mock
    private UserService userService;

    @Mock
    private TutorService tutorService;

    @Mock
    private EmailService emailService;

    private ReservationServiceImpl reservationService;

    /** An hour of a given day, as the instant the browser sends for that block. */
    private static OffsetDateTime atAgendaZone(final int year, final int month, final int day, final int hour) {
        return ZonedDateTime.of(year, month, day, hour, 0, 0, 0, TimeSlot.AGENDA_ZONE).toOffsetDateTime();
    }

    /** A time of the Monday to come, or of one of the days after it. */
    private static OffsetDateTime onAgendaMonday(final LocalTime time, final int daysLater) {
        return AGENDA_MONDAY.plusDays(daysLater).withHour(time.getHour()).withMinute(time.getMinute());
    }

    private static Tutor tutor() {
        return Tutor.builder(TUTOR_ID)
                .published(true)
                .user(new User(TUTOR_ID, TUTOR_EMAIL, null, "Bruno Díaz", null, "es", OffsetDateTime.now()))
                .languages(Collections.singletonList(new TutorLanguage(
                        1L, TUTOR_ID, Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2,
                        new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY)))
                .availability(Arrays.asList(
                        new WeeklyTimeRange(MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)),
                        new WeeklyTimeRange(MONDAY, LocalTime.of(14, 0), LocalTime.of(15, 0))))
                .build();
    }

    private static Reservation persisted() {
        return new Reservation(RESERVATION_ID, TUTOR_ID, STUDENT_ID, Language.EN, null,
                OffsetDateTime.now(), OffsetDateTime.now(), "PENDING",
                new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now(), null);
    }

    /**
     * Every case reaches the tutor lookup, but only the ones that get past the
     * agenda check touch the DAO or the collaborators behind it.
     */
    private void givenTutorWithGapInAgenda() {
        when(tutorService.getPublishedById(TUTOR_ID)).thenReturn(tutor());
        lenient().when(userService.getOrCreate(anyString(), anyString(), anyString()))
                .thenReturn(new User(STUDENT_ID, STUDENT_EMAIL, null, STUDENT_NAME, null, "es", OffsetDateTime.now()));
        lenient().when(reservationDao.create(anyLong(), anyLong(), any(), any(), any(), any(), any(), anyString()))
                .thenReturn(persisted());
        reservationService = new ReservationServiceImpl(reservationDao, userService, tutorService, emailService);
    }

    private Reservation book(final OffsetDateTime start, final OffsetDateTime end) {
        return reservationService.createReservation(TUTOR_ID, STUDENT_EMAIL, STUDENT_NAME, Language.EN, start, end);
    }

    @Test
    void bookingOneContinuousBlockOfTheAgendaSucceeds() {
        givenTutorWithGapInAgenda();
        when(reservationDao.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(false);

        final Reservation reservation = book(MONDAY_MORNING, MONDAY_MORNING.plusHours(1));

        assertEquals(RESERVATION_ID, reservation.getReservationId());
    }

    /**
     * The bug this test pins down: picking 09:00 and 14:00 used to travel as the
     * single span 09:00-15:00 and book the five hours in between, which the
     * tutor never offered.
     */
    @Test
    void aSpanStretchingOverTheGapInTheAgendaIsRefused() {
        givenTutorWithGapInAgenda();

        final ReservationRejectedException rejected = assertThrows(
                ReservationOutsideAvailabilityException.class,
                () -> book(MONDAY_MORNING, MONDAY_MORNING.withHour(15)));

        assertEquals(ReservationRejection.OUTSIDE_AVAILABILITY, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void aSpanOnADayTheTutorDoesNotWorkIsRefused() {
        givenTutorWithGapInAgenda();

        assertThrows(ReservationOutsideAvailabilityException.class,
                () -> book(MONDAY_MORNING.plusDays(1), MONDAY_MORNING.plusDays(1).plusHours(1)));
    }

    // Times of the Monday to come, which is the day the agenda under test opens.
    @CsvSource({
            // start,    end,      days from that Monday to the end,   what is wrong with it
            "10:00,      09:00,    0,    inverted",
            "09:00,      09:00,    0,    empty",
            "09:10,      09:40,    0,    not aligned to the 30' grid",
            "09:00,      09:00,    1,    spills into the next day",
            "08:30,      09:30,    0,    starts before the agenda opens",
            "09:30,      10:30,    0,    ends after the agenda closes"
    })
    @ParameterizedTest(name = "{3}")
    void aMalformedOrOutOfAgendaSpanIsRefused(final LocalTime start, final LocalTime end,
                                              final int endDaysLater, final String reason) {
        givenTutorWithGapInAgenda();

        assertThrows(ReservationOutsideAvailabilityException.class,
                () -> book(onAgendaMonday(start, 0), onAgendaMonday(end, endDaysLater)));
    }

    @Test
    void aSpanAlreadyTakenByAnotherReservationIsRefused() {
        givenTutorWithGapInAgenda();
        when(reservationDao.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(true);

        final ReservationRejectedException rejected = assertThrows(
                ReservationConflictException.class,
                () -> book(MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        assertEquals(ReservationRejection.CONFLICT, rejected.getRejection());
    }

    @Test
    void aTutorCannotBookAClassWithThemselves() {
        givenTutorWithGapInAgenda();
        when(reservationDao.hasOverlappingReservation(anyLong(), any(), any())).thenReturn(false);

        final ReservationRejectedException rejected = assertThrows(
                ReservationEmailIsTutorEmailException.class,
                () -> reservationService.createReservation(TUTOR_ID, TUTOR_EMAIL, STUDENT_NAME, Language.EN,
                        MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

        assertEquals(ReservationRejection.EMAIL_IS_TUTOR, rejected.getRejection());
    }

    @Test
    void aSpanThatStartsInThePastIsRefused() {
        givenTutorWithGapInAgenda();
        final OffsetDateTime aLongTimeAgo = atAgendaZone(2000, 1, 3, 9);

        final ReservationRejectedException rejected = assertThrows(
                ReservationInThePastException.class,
                () -> book(aLongTimeAgo, aLongTimeAgo.plusHours(1)));

        assertEquals(ReservationRejection.PAST_START, rejected.getRejection());
        assertEquals(TUTOR_ID, rejected.getTutorId());
    }

    @Test
    void aLanguageTheTutorDoesNotTeachIsRefused() {
        givenTutorWithGapInAgenda();

        final ReservationRejectedException rejected = assertThrows(
                TutorLanguageNotOfferedException.class,
                () -> reservationService.createReservation(TUTOR_ID, STUDENT_EMAIL, STUDENT_NAME, Language.FR,
                        MONDAY_MORNING, MONDAY_MORNING.plusHours(1)));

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
        reservationService = new ReservationServiceImpl(reservationDao, userService, tutorService, emailService);

        final OffsetDateTime start = atAgendaZone(2026, 9, 7, 23);
        final OffsetDateTime end = atAgendaZone(2026, 9, 8, 0);
        final Reservation endsAtMidnight = new Reservation(
                1L, TUTOR_ID, STUDENT_ID, Language.EN, null, start, end, "PENDING",
                new BigDecimal("8000"), TutorLanguage.DEFAULT_CURRENCY, OffsetDateTime.now(), null);
        when(reservationDao.findActiveByTutorId(TUTOR_ID)).thenReturn(List.of(endsAtMidnight));

        final boolean[][] grid = reservationService.getBookedGridByTutorId(TUTOR_ID);

        // Monday = row 0; slot 46 = 23:00-23:30, slot 47 = 23:30-00:00.
        assertTrue(grid[0][46], "23:00-23:30 must be busy");
        assertTrue(grid[0][47], "23:30-00:00 must be busy");
    }
}
