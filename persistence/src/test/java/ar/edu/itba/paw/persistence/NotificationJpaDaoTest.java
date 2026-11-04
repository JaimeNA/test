package ar.edu.itba.paw.persistence;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Notification;
import ar.edu.itba.paw.model.NotificationType;
import ar.edu.itba.paw.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class NotificationJpaDaoTest {

    private static final String REQUESTED = "RESERVATION_REQUESTED";

    @Autowired
    private NotificationJpaDao notificationDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    private long recipientId;
    private long otherId;
    private User recipient;
    private User other;

    @BeforeEach
    void insertUsers() {
        recipientId = insertUser("recipient@example.com", "Bruno Diaz");
        otherId = insertUser("other@example.com", "Ana Perez");
        recipient = em.find(User.class, recipientId);
        other = em.find(User.class, otherId);
    }

    @Test
    void createAllInsertsEveryNotification() {
        // Arrange
        final List<Notification> notifications = List.of(
                new Notification(recipient, other, NotificationType.REVIEW_RECEIVED),
                new Notification(recipient, other, NotificationType.CLASS_COMPLETED_REVIEW, utc(11)));

        // Act
        notificationDao.createAll(notifications);

        // Assert
        em.flush();
        assertEquals(2, countFor(recipientId));
    }

    @Test
    void findByIdReturnsTheNotification() {
        // Arrange
        final long id = insertNotification(recipientId, otherId, REQUESTED, utc(9), null);

        // Act
        final Notification found = notificationDao.findById(id).orElseThrow(AssertionError::new);

        // Assert
        assertEquals(id, found.getNotificationId());
        assertEquals(NotificationType.RESERVATION_REQUESTED, found.getType());
        assertEquals(recipientId, found.getRecipient().getUserId());
    }

    @Test
    void findByIdIsEmptyForAnUnknownId() {
        // Arrange
        final long unknownId = 999_999L;

        // Act
        final boolean found = notificationDao.findById(unknownId).isPresent();

        // Assert
        assertFalse(found);
    }

    @Test
    void findRecentByRecipientReturnsOnlyOwnNewestFirstWithTheActor() {
        // Arrange
        final long older = insertNotification(recipientId, otherId, REQUESTED, utc(9), null);
        final long newer = insertNotification(recipientId, otherId, REQUESTED, utc(10), null);
        insertNotification(otherId, recipientId, REQUESTED, utc(11), null);

        // Act
        final List<Notification> found = notificationDao.findRecentByRecipient(recipient, 10);

        // Assert
        assertEquals(List.of(newer, older),
                found.stream().map(Notification::getNotificationId).collect(Collectors.toList()));
        assertEquals("Ana Perez", found.get(0).getActor().getName());
    }

    @Test
    void findRecentByRecipientBreaksTiesByIdDescending() {
        // Arrange
        final long first = insertNotification(recipientId, otherId, REQUESTED, utc(9), null);
        final long second = insertNotification(recipientId, otherId, REQUESTED, utc(9), null);

        // Act
        final List<Notification> found = notificationDao.findRecentByRecipient(recipient, 10);

        // Assert
        assertEquals(List.of(second, first),
                found.stream().map(Notification::getNotificationId).collect(Collectors.toList()));
    }

    @Test
    void findRecentByRecipientRespectsTheLimit() {
        // Arrange
        insertNotification(recipientId, otherId, REQUESTED, utc(9), null);
        final long newest = insertNotification(recipientId, otherId, REQUESTED, utc(10), null);

        // Act
        final List<Notification> found = notificationDao.findRecentByRecipient(recipient, 1);

        // Assert
        assertEquals(1, found.size());
        assertEquals(newest, found.get(0).getNotificationId());
    }

    @Test
    void countUnreadByRecipientCountsOnlyOwnUnread() {
        // Arrange
        insertNotification(recipientId, otherId, REQUESTED, utc(9), null);
        insertNotification(recipientId, otherId, REQUESTED, utc(10), utc(12));
        insertNotification(otherId, recipientId, REQUESTED, utc(11), null);

        // Act
        final int unread = notificationDao.countUnreadByRecipient(recipient);

        // Assert
        assertEquals(1, unread);
    }

    @Test
    void markReadMarksOnlyThatNotificationTheFirstTime() {
        // Arrange
        final long target = insertNotification(recipientId, otherId, REQUESTED, utc(9), null);
        final long untouched = insertNotification(recipientId, otherId, REQUESTED, utc(10), null);
        final Notification notification = em.find(Notification.class, target);

        // Act
        final int updated = notificationDao.markRead(notification, utc(12));

        // Assert
        assertEquals(1, updated);
        assertEquals(1, countReadFor(target));
        assertEquals(0, countReadFor(untouched));
    }

    @Test
    void markReadUpdatesNothingWhenAlreadyRead() {
        // Arrange
        final long target = insertNotification(recipientId, otherId, REQUESTED, utc(9), utc(10));
        final Notification notification = em.find(Notification.class, target);

        // Act
        final int updated = notificationDao.markRead(notification, utc(12));

        // Assert
        assertEquals(0, updated);
    }

    @Test
    void markAllReadByRecipientMarksOnlyThatRecipientsUnread() {
        // Arrange
        final long mine = insertNotification(recipientId, otherId, REQUESTED, utc(9), null);
        final long theirs = insertNotification(otherId, recipientId, REQUESTED, utc(10), null);

        // Act
        final int updated = notificationDao.markAllReadByRecipient(recipient, utc(12));

        // Assert
        assertEquals(1, updated);
        assertEquals(1, countReadFor(mine));
        assertEquals(0, countReadFor(theirs));
    }

    @Test
    void deleteOlderThanDeletesOnlyTheOlderOnes() {
        // Arrange
        insertNotification(recipientId, otherId, REQUESTED, utc(9), null);
        insertNotification(recipientId, otherId, REQUESTED, utc(15), null);

        // Act
        final int deleted = notificationDao.deleteOlderThan(utc(12));

        // Assert
        assertEquals(1, deleted);
        assertEquals(1, countFor(recipientId));
    }

    // --- fixture helpers (raw SQL only) ---

    private long insertUser(final String email, final String name) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, name, "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private long insertNotification(final long forRecipientId, final long forActorId, final String type,
                                    final OffsetDateTime createdAt, final OffsetDateTime readAt) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO notifications (recipient_id, actor_id, type, created_at, read_at) VALUES (?, ?, ?, ?, ?)",
                forRecipientId, forActorId, type, Timestamp.from(createdAt.toInstant()),
                readAt == null ? null : Timestamp.from(readAt.toInstant()));
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(notification_id) FROM notifications", Long.class);
    }

    private int countFor(final long forRecipientId) {
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE recipient_id = ?", Integer.class, forRecipientId);
    }

    private int countReadFor(final long notificationId) {
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE notification_id = ? AND read_at IS NOT NULL",
                Integer.class, notificationId);
    }

    private static OffsetDateTime utc(final int hour) {
        return OffsetDateTime.of(2026, 9, 7, hour, 0, 0, 0, ZoneOffset.UTC);
    }
}
