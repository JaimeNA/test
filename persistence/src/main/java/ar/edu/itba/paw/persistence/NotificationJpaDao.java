package ar.edu.itba.paw.persistence;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Notification;
import ar.edu.itba.paw.model.User;

@Repository
public class NotificationJpaDao implements NotificationDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void createAll(final List<Notification> notifications) {
        notifications.forEach(em::persist);
    }

    @Override
    public Optional<Notification> findById(final long notificationId) {
        return Optional.ofNullable(em.find(Notification.class, notificationId));
    }

    @Override
    public List<Notification> findRecentByRecipient(final User recipient, final int limit) {
        // A top-N list, not an OFFSET page, and the only join is to-one: no row is cut.
        return em.createQuery(
                "SELECT n FROM Notification n JOIN FETCH n.actor "
                + "WHERE n.recipient.userId = :recipientId "
                + "ORDER BY n.createdAt DESC, n.notificationId DESC", Notification.class)
                .setParameter("recipientId", recipient.getUserId())
                .setMaxResults(limit)
                .getResultList();
    }

    @Override
    public int countUnreadByRecipient(final User recipient) {
        return ((Long) em.createQuery(
                "SELECT COUNT(n) FROM Notification n WHERE n.recipient.userId = :recipientId AND n.readAt IS NULL")
                .setParameter("recipientId", recipient.getUserId())
                .getSingleResult()).intValue();
    }

    @Override
    public int markRead(final Notification notification, final OffsetDateTime now) {
        return em.createQuery(
                "UPDATE Notification n SET n.readAt = :now "
                + "WHERE n.notificationId = :notificationId AND n.readAt IS NULL")
                .setParameter("now", now)
                .setParameter("notificationId", notification.getNotificationId())
                .executeUpdate();
    }

    @Override
    public int markAllReadByRecipient(final User recipient, final OffsetDateTime now) {
        return em.createQuery(
                "UPDATE Notification n SET n.readAt = :now "
                + "WHERE n.recipient.userId = :recipientId AND n.readAt IS NULL")
                .setParameter("now", now)
                .setParameter("recipientId", recipient.getUserId())
                .executeUpdate();
    }

    @Override
    public int deleteOlderThan(final OffsetDateTime cutoff) {
        return em.createQuery("DELETE FROM Notification n WHERE n.createdAt < :cutoff")
                .setParameter("cutoff", cutoff)
                .executeUpdate();
    }
}
