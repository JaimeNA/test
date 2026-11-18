package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.Notification;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.User;

/**
 * The in-app notifications (the bell). The {@code notify*} methods are called
 * by the service that performs the action, inside its transaction: the
 * notification is stored or rolled back together with the action. They return
 * what they created: nothing for a recipient who turned that category off (see
 * {@link ar.edu.itba.paw.model.NotificationPreferences}).
 */
public interface NotificationService {

    /** How many rows the sweeps that notify in bulk (reminders, review invitations) handle per query. */
    int NOTIFICATION_PAGE_SIZE = 200;

    /** How many notifications the bell lists. */
    int NOTIFICATION_DROPDOWN_SIZE = 20;

    /** How long a notification is kept before the daily purge deletes it. */
    int NOTIFICATION_RETENTION_DAYS = 30;

    /** When the purge of old notifications runs: daily, at 03:00 UTC. */
    String NOTIFICATION_PURGE_SCHEDULE = "0 0 3 * * ?";

    /** Tells the tutor a student asked for a class. */
    Optional<Notification> notifyReservationRequested(Reservation reservation);

    /** Tells the tutor a student asked for a recurring class. */
    Optional<Notification> notifyReservationRequested(RecurringReservation recurringReservation);

    /** Tells the student their request was accepted. */
    Optional<Notification> notifyReservationConfirmed(Reservation reservation);

    Optional<Notification> notifyReservationConfirmed(RecurringReservation recurringReservation);

    /**
     * Tells the student the tutor declined (the reservation is still PENDING) or cancelled (it is
     * CONFIRMED) the class. Call it before the reservation is deleted, with the state it had.
     */
    Optional<Notification> notifyReservationCancelledByTutor(Reservation reservation);

    Optional<Notification> notifyReservationCancelledByTutor(RecurringReservation recurringReservation);

    /** Tells the tutor the student cancelled the class. */
    Optional<Notification> notifyReservationCancelledByStudent(Reservation reservation);

    Optional<Notification> notifyReservationCancelledByStudent(RecurringReservation recurringReservation);

    /** One reminder for the student and one for the tutor, per reservation. */
    List<Notification> notifyReminders(List<Reservation> reservations);

    /** Like {@link #notifyReminders}, for the class each series has on {@code date}. */
    List<Notification> notifyRecurringReminders(List<RecurringReservation> recurringReservations, LocalDate date);

    /** Tells both the student and the tutor of each reservation that the request expired unanswered. */
    List<Notification> notifyRequestsExpired(List<Reservation> reservations);

    /** Invites the student to review the tutor: one per (student, tutor) pair, however many classes ended. */
    List<Notification> notifyClassesCompleted(List<ClassRecord> classRecords);

    /** Tells the tutor a student reviewed them. */
    Optional<Notification> notifyReviewReceived(User tutor, User student);

    /** Tells the user they have been made admin. */
    Optional<Notification> notifyMadeAdmin(User user);

    /**
     * Returns a notification by its id.
     *
     * @throws ar.edu.itba.paw.model.exceptions.NotificationNotFoundException if it does not exist.
     */
    Notification getById(long notificationId);

    /** The newest {@link #NOTIFICATION_DROPDOWN_SIZE} notifications of the user. */
    List<Notification> getRecent(User user);

    int countUnread(User user);

    /**
     * Marks the notification as read and returns it, so the caller can send the user where it points.
     *
     * @throws ar.edu.itba.paw.model.exceptions.NotificationNotFoundException if it does not exist.
     */
    Notification open(long notificationId);

    void markAllAsRead(User user);

    /** Deletes the notifications older than {@link #NOTIFICATION_RETENTION_DAYS}; runs daily. */
    int purgeOld();
}
