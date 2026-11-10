package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Notification;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.NotificationType;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.NotificationNotFoundException;
import ar.edu.itba.paw.persistence.NotificationDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    private static final long TUTOR_ID = 1L;
    private static final long STUDENT_ID = 2L;
    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final OffsetDateTime CLASS_START = OffsetDateTime.of(2026, 11, 3, 13, 0, 0, 0, ZoneOffset.UTC);
    private static final OffsetDateTime CLASS_END = CLASS_START.plusHours(1);

    @Mock
    private NotificationDao notificationDao;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private User tutorUser;
    private User student;
    private Tutor tutor;

    @BeforeEach
    void setUp() {
        tutorUser = new User(TUTOR_ID, "tutor@test.com", "hash", "Tutor Test", null, AppLocale.ES, ZONE,
                OffsetDateTime.now(), true);
        student = new User(STUDENT_ID, "ana@test.com", null, "Ana Perez", null, AppLocale.ES, ZONE,
                OffsetDateTime.now(), true);
        tutor = Tutor.builder(TUTOR_ID).published(true).user(tutorUser).build();
    }

    private static User userWith(final long id, final NotificationPreferences preferences) {
        return new User(id, "u" + id + "@test.com", null, "User " + id, null, AppLocale.ES, ZONE,
                OffsetDateTime.now(), null, null, true, preferences);
    }

    private Reservation reservation(final ReservationState state) {
        return new Reservation(10L, tutor, student, Language.EN, CLASS_START, CLASS_END, state,
                new BigDecimal("5000"), "ARS", OffsetDateTime.now(), null);
    }

    private RecurringReservation series(final ReservationState state) {
        return new RecurringReservation(20L, tutor, student, Language.EN, (short) 1, LocalTime.of(13, 0),
                LocalTime.of(14, 0), CLASS_START.toLocalDate(), state, new BigDecimal("5000"), "ARS",
                OffsetDateTime.now(), null);
    }

    private ClassRecord classRecord(final User forStudent, final User forTutor, final OffsetDateTime end) {
        final ClassRecord record = mock(ClassRecord.class);
        lenient().when(record.getStudent()).thenReturn(forStudent);
        lenient().when(record.getTutor()).thenReturn(forTutor);
        lenient().when(record.getTimeEnd()).thenReturn(end);
        return record;
    }

    @Test
    void notifyReservationRequestedTellsTheTutorAboutTheStudent() {
        // Arrange
        final Reservation reservation = reservation(ReservationState.PENDING);

        // Act
        final Notification created = notificationService.notifyReservationRequested(reservation).orElseThrow();

        // Assert
        assertSame(tutorUser, created.getRecipient());
        assertSame(student, created.getActor());
        assertEquals(NotificationType.RESERVATION_REQUESTED, created.getType());
        assertEquals(10L, created.getReservationId());
        assertNull(created.getRecurringReservationId());
        assertEquals(CLASS_START, created.getClassTime());
    }

    @Test
    void notifyReservationRequestedForASeriesPointsAtTheSeriesAndItsFirstClass() {
        // Arrange
        final RecurringReservation series = series(ReservationState.PENDING);

        // Act
        final Notification created = notificationService.notifyReservationRequested(series).orElseThrow();

        // Assert
        assertSame(tutorUser, created.getRecipient());
        assertSame(student, created.getActor());
        assertEquals(NotificationType.RESERVATION_REQUESTED, created.getType());
        assertNull(created.getReservationId());
        assertEquals(20L, created.getRecurringReservationId());
        assertEquals(true, created.isRecurring());
        assertEquals(series.getFirstClassStartInstant(), created.getClassTime());
    }

    @Test
    void notifyReservationConfirmedTellsTheStudentAboutTheTutor() {
        // Arrange
        final Reservation reservation = reservation(ReservationState.PENDING);

        // Act
        final Notification created = notificationService.notifyReservationConfirmed(reservation).orElseThrow();

        // Assert
        assertSame(student, created.getRecipient());
        assertSame(tutorUser, created.getActor());
        assertEquals(NotificationType.RESERVATION_CONFIRMED, created.getType());
    }

    @Test
    void notifyReservationConfirmedForASeriesIsOneRecurringNotification() {
        // Arrange
        final RecurringReservation series = series(ReservationState.PENDING);

        // Act
        final Notification created = notificationService.notifyReservationConfirmed(series).orElseThrow();

        // Assert
        assertSame(student, created.getRecipient());
        assertSame(tutorUser, created.getActor());
        assertEquals(20L, created.getRecurringReservationId());
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING, RESERVATION_REJECTED",
            "CONFIRMED, RESERVATION_CANCELLED_BY_TUTOR"
    })
    void notifyReservationCancelledByTutorTellsTheStudentAndTellsDeclinesFromCancellations(
            final ReservationState state, final NotificationType expected) {
        // Arrange
        final Reservation reservation = reservation(state);

        // Act
        final Notification created = notificationService.notifyReservationCancelledByTutor(reservation).orElseThrow();

        // Assert
        assertSame(student, created.getRecipient());
        assertSame(tutorUser, created.getActor());
        assertEquals(expected, created.getType());
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING, RESERVATION_REJECTED",
            "CONFIRMED, RESERVATION_CANCELLED_BY_TUTOR"
    })
    void notifyReservationCancelledByTutorForASeriesTellsDeclinesFromCancellations(
            final ReservationState state, final NotificationType expected) {
        // Arrange
        final RecurringReservation series = series(state);

        // Act
        final Notification created = notificationService.notifyReservationCancelledByTutor(series).orElseThrow();

        // Assert
        assertSame(student, created.getRecipient());
        assertEquals(expected, created.getType());
        assertEquals(20L, created.getRecurringReservationId());
    }

    @Test
    void notifyReservationCancelledByStudentTellsTheTutorAboutTheStudent() {
        // Arrange
        final Reservation reservation = reservation(ReservationState.CONFIRMED);

        // Act
        final Notification created = notificationService.notifyReservationCancelledByStudent(reservation).orElseThrow();

        // Assert
        assertSame(tutorUser, created.getRecipient());
        assertSame(student, created.getActor());
        assertEquals(NotificationType.RESERVATION_CANCELLED_BY_STUDENT, created.getType());
    }

    @Test
    void notifyReservationCancelledByStudentForASeriesTellsTheTutor() {
        // Arrange
        final RecurringReservation series = series(ReservationState.CONFIRMED);

        // Act
        final Notification created = notificationService.notifyReservationCancelledByStudent(series).orElseThrow();

        // Assert
        assertSame(tutorUser, created.getRecipient());
        assertEquals(NotificationType.RESERVATION_CANCELLED_BY_STUDENT, created.getType());
        assertEquals(20L, created.getRecurringReservationId());
    }

    @Test
    void notifyRemindersCreatesOneForTheStudentAndOneForTheTutorPerReservation() {
        // Arrange
        final List<Reservation> reservations = List.of(reservation(ReservationState.CONFIRMED));

        // Act
        final List<Notification> created = notificationService.notifyReminders(reservations);

        // Assert
        assertEquals(2, created.size());
        assertEquals(NotificationType.RESERVATION_REMINDER_STUDENT, created.get(0).getType());
        assertSame(student, created.get(0).getRecipient());
        assertSame(tutorUser, created.get(0).getActor());
        assertEquals(NotificationType.RESERVATION_REMINDER_TUTOR, created.get(1).getType());
        assertSame(tutorUser, created.get(1).getRecipient());
        assertSame(student, created.get(1).getActor());
        assertEquals(CLASS_START, created.get(0).getClassTime());
    }

    @Test
    void notifyRecurringRemindersUseTheClassOfTheGivenDay() {
        // Arrange
        final RecurringReservation series = series(ReservationState.CONFIRMED);
        final LocalDate day = LocalDate.of(2026, 11, 10);

        // Act
        final List<Notification> created = notificationService.notifyRecurringReminders(List.of(series), day);

        // Assert
        assertEquals(2, created.size());
        assertEquals(day.atTime(13, 0).atOffset(ZoneOffset.UTC), created.get(0).getClassTime());
        assertEquals(20L, created.get(0).getRecurringReservationId());
        assertEquals(NotificationType.RESERVATION_REMINDER_STUDENT, created.get(0).getType());
        assertEquals(NotificationType.RESERVATION_REMINDER_TUTOR, created.get(1).getType());
    }

    @Test
    void notifyRequestsExpiredTellsBothPartiesOfEachReservation() {
        // Arrange
        final List<Reservation> reservations = List.of(reservation(ReservationState.PENDING));

        // Act
        final List<Notification> created = notificationService.notifyRequestsExpired(reservations);

        // Assert
        assertEquals(2, created.size());
        assertEquals(NotificationType.REQUEST_EXPIRED_STUDENT, created.get(0).getType());
        assertSame(student, created.get(0).getRecipient());
        assertEquals(NotificationType.REQUEST_EXPIRED_TUTOR, created.get(1).getType());
        assertSame(tutorUser, created.get(1).getRecipient());
    }

    @Test
    void notifyClassesCompletedInvitesTheStudentToReviewTheTutor() {
        // Arrange
        final List<ClassRecord> records = List.of(classRecord(student, tutorUser, CLASS_END));

        // Act
        final List<Notification> created = notificationService.notifyClassesCompleted(records);

        // Assert
        assertEquals(1, created.size());
        assertSame(student, created.get(0).getRecipient());
        assertSame(tutorUser, created.get(0).getActor());
        assertEquals(NotificationType.CLASS_COMPLETED_REVIEW, created.get(0).getType());
        assertEquals(CLASS_END, created.get(0).getClassTime());
    }

    @Test
    void notifyClassesCompletedInvitesOncePerStudentAndTutorPair() {
        // Arrange
        final User otherStudent = new User(3L, "leo@test.com", null, "Leo Gomez", null, AppLocale.ES, ZONE,
                OffsetDateTime.now(), true);
        final List<ClassRecord> records = List.of(
                classRecord(student, tutorUser, CLASS_END),
                classRecord(student, tutorUser, CLASS_END.plusDays(1)),
                classRecord(otherStudent, tutorUser, CLASS_END));

        // Act
        final List<Notification> created = notificationService.notifyClassesCompleted(records);

        // Assert
        assertEquals(List.of(student, otherStudent), created.stream().map(Notification::getRecipient).toList());
    }

    @Test
    void notifyReviewReceivedTellsTheTutorAboutTheStudentWithoutAClass() {
        // Arrange: tutorUser and student from setUp

        // Act
        final Notification created = notificationService.notifyReviewReceived(tutorUser, student).orElseThrow();

        // Assert
        assertSame(tutorUser, created.getRecipient());
        assertSame(student, created.getActor());
        assertEquals(NotificationType.REVIEW_RECEIVED, created.getType());
        assertNull(created.getClassTime());
        assertNull(created.getReservationId());
        assertNull(created.getRecurringReservationId());
    }

    @Test
    void notifyReservationRequestedCreatesNothingWhenTheTutorTurnedReservationsOff() {
        // Arrange
        tutorUser = userWith(TUTOR_ID, new NotificationPreferences(false, true, true, true));
        tutor = Tutor.builder(TUTOR_ID).published(true).user(tutorUser).build();
        final Reservation reservation = reservation(ReservationState.PENDING);

        // Act
        final Optional<Notification> created = notificationService.notifyReservationRequested(reservation);

        // Assert
        assertTrue(created.isEmpty());
    }

    @Test
    void notifyReservationCancelledByTutorCreatesNothingWhenTheStudentTurnedCancellationsOff() {
        // Arrange
        student = userWith(STUDENT_ID, new NotificationPreferences(true, false, true, true));
        final Reservation reservation = reservation(ReservationState.CONFIRMED);

        // Act
        final Optional<Notification> created = notificationService.notifyReservationCancelledByTutor(reservation);

        // Assert
        assertTrue(created.isEmpty());
    }

    /** A declined request is a cancellation for the student, not a reservation notice. */
    @Test
    void aDeclinedRequestFollowsCancellationsNotReservations() {
        // Arrange
        student = userWith(STUDENT_ID, new NotificationPreferences(false, true, true, true));
        final Reservation pending = reservation(ReservationState.PENDING);

        // Act
        final Notification created = notificationService.notifyReservationCancelledByTutor(pending).orElseThrow();

        // Assert
        assertEquals(NotificationType.RESERVATION_REJECTED, created.getType());
    }

    @Test
    void notifyReviewReceivedCreatesNothingWhenTheTutorTurnedReviewsOff() {
        // Arrange
        tutorUser = userWith(TUTOR_ID, new NotificationPreferences(true, true, true, false));

        // Act
        final Optional<Notification> created = notificationService.notifyReviewReceived(tutorUser, student);

        // Assert
        assertTrue(created.isEmpty());
    }

    /** Account notices are not a choice: they reach the user whatever they turned off. */
    @Test
    void notifyMadeAdminIsCreatedEvenWithEveryCategoryOff() {
        // Arrange
        final User allOff = userWith(STUDENT_ID, new NotificationPreferences(false, false, false, false));

        // Act
        final Notification created = notificationService.notifyMadeAdmin(allOff).orElseThrow();

        // Assert
        assertEquals(NotificationType.MADE_ADMIN, created.getType());
    }

    @Test
    void notifyRemindersSkipsOnlyTheRecipientsWhoTurnedRemindersOff() {
        // Arrange
        student = userWith(STUDENT_ID, new NotificationPreferences(true, true, false, true));
        final List<Reservation> reservations = List.of(reservation(ReservationState.CONFIRMED));

        // Act
        final List<Notification> created = notificationService.notifyReminders(reservations);

        // Assert
        assertEquals(1, created.size());
        assertEquals(NotificationType.RESERVATION_REMINDER_TUTOR, created.get(0).getType());
        assertSame(tutorUser, created.get(0).getRecipient());
    }

    @Test
    void notifyRequestsExpiredSkipsTheRecipientsWhoTurnedReservationsOff() {
        // Arrange
        tutorUser = userWith(TUTOR_ID, new NotificationPreferences(false, true, true, true));
        tutor = Tutor.builder(TUTOR_ID).published(true).user(tutorUser).build();
        final List<Reservation> reservations = List.of(reservation(ReservationState.PENDING));

        // Act
        final List<Notification> created = notificationService.notifyRequestsExpired(reservations);

        // Assert
        assertEquals(1, created.size());
        assertEquals(NotificationType.REQUEST_EXPIRED_STUDENT, created.get(0).getType());
        assertSame(student, created.get(0).getRecipient());
    }

    @Test
    void getByIdThrowsWhenTheNotificationDoesNotExist() {
        // Arrange
        when(notificationDao.findById(99L)).thenReturn(Optional.empty());

        // Act
        final NotificationNotFoundException thrown = assertThrows(NotificationNotFoundException.class,
                () -> notificationService.getById(99L));

        // Assert
        assertEquals(99L, thrown.getNotificationId());
    }

    @Test
    void openThrowsWhenTheNotificationDoesNotExist() {
        // Arrange
        when(notificationDao.findById(99L)).thenReturn(Optional.empty());

        // Act
        final NotificationNotFoundException thrown = assertThrows(NotificationNotFoundException.class,
                () -> notificationService.open(99L));

        // Assert
        assertEquals(99L, thrown.getNotificationId());
    }

    @Test
    void openReturnsTheNotification() {
        // Arrange
        final Notification notification = new Notification(student, tutorUser,
                NotificationType.RESERVATION_CONFIRMED, reservation(ReservationState.CONFIRMED));
        when(notificationDao.findById(5L)).thenReturn(Optional.of(notification));

        // Act
        final Notification opened = notificationService.open(5L);

        // Assert
        assertSame(notification, opened);
    }

    @Test
    void getRecentReturnsWhatTheDaoHasForTheUser() {
        // Arrange
        final List<Notification> recent = List.of(new Notification(student, tutorUser, NotificationType.REVIEW_RECEIVED));
        when(notificationDao.findRecentByRecipient(student, NotificationService.NOTIFICATION_DROPDOWN_SIZE))
                .thenReturn(recent);

        // Act
        final List<Notification> found = notificationService.getRecent(student);

        // Assert
        assertEquals(recent, found);
    }

    @Test
    void countUnreadReturnsWhatTheDaoCounts() {
        // Arrange
        when(notificationDao.countUnreadByRecipient(student)).thenReturn(3);

        // Act
        final int unread = notificationService.countUnread(student);

        // Assert
        assertEquals(3, unread);
    }

    @Test
    void purgeOldReturnsHowManyWereDeleted() {
        // Arrange
        when(notificationDao.deleteOlderThan(any())).thenReturn(7);

        // Act
        final int deleted = notificationService.purgeOld();

        // Assert
        assertEquals(7, deleted);
    }
}
