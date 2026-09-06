package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;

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

    // Monday of an ordinary week, so weekday arithmetic has nothing special to it.
    private static final LocalDateTime MONDAY_MORNING = LocalDateTime.of(2026, 9, 7, 9, 0);

    @Mock
    private ReservationDao reservationDao;

    @Mock
    private UserService userService;

    @Mock
    private TutorService tutorService;

    @Mock
    private EmailService emailService;

    private ReservationServiceImpl reservationService;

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
                OffsetDateTime.now(), OffsetDateTime.now(), "pendiente",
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

    private Reservation book(final LocalDateTime start, final LocalDateTime end) {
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

    @CsvSource({
            // start,             end,                  what is wrong with it
            "2026-09-07T10:00,    2026-09-07T09:00,     inverted",
            "2026-09-07T09:00,    2026-09-07T09:00,     empty",
            "2026-09-07T09:10,    2026-09-07T09:40,     not aligned to the 30' grid",
            "2026-09-07T09:00,    2026-09-08T09:00,     spills into the next day",
            "2026-09-07T08:30,    2026-09-07T09:30,     starts before the agenda opens",
            "2026-09-07T09:30,    2026-09-07T10:30,     ends after the agenda closes"
    })
    @ParameterizedTest(name = "{2}")
    void aMalformedOrOutOfAgendaSpanIsRefused(final LocalDateTime start, final LocalDateTime end, final String reason) {
        givenTutorWithGapInAgenda();

        assertThrows(ReservationOutsideAvailabilityException.class, () -> book(start, end));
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
        final LocalDateTime aLongTimeAgo = LocalDateTime.of(2000, 1, 3, 9, 0);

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
}
