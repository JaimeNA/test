package ar.edu.itba.paw.persistence;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.Notification;
import ar.edu.itba.paw.model.User;

public interface NotificationDao {

    /** Stores all of them: one insert each, no lookups. */
    void createAll(List<Notification> notifications);

    Optional<Notification> findById(long notificationId);

    /** The newest {@code limit} notifications of the recipient, with their actor loaded, newest first. */
    List<Notification> findRecentByRecipient(User recipient, int limit);

    int countUnreadByRecipient(User recipient);

    /**
     * Marks one notification as read, if it is not already.
     *
     * @return how many rows were updated: 0 or 1.
     */
    int markRead(Notification notification, OffsetDateTime now);

    /**
     * Marks every unread notification of the recipient as read, in one statement.
     *
     * @return how many rows were updated.
     */
    int markAllReadByRecipient(User recipient, OffsetDateTime now);

    /**
     * Deletes every notification created before {@code cutoff}, in one statement.
     *
     * @return how many rows were deleted.
     */
    int deleteOlderThan(OffsetDateTime cutoff);
}
