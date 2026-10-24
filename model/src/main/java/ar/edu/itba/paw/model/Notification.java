package ar.edu.itba.paw.model;

import java.time.OffsetDateTime;
import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

/**
 * Something that happened to a user that they should hear about in the app.
 * Only the facts are stored (who, what, which class); the text is written by
 * the view in the viewer's language and zone.
 *
 * <p>The reservation ids carry no foreign key on purpose: cancelling or
 * expiring a reservation deletes its row, and the notification about it has
 * to outlive it. For the reservation types exactly one of the two is set; for
 * review types, neither.</p>
 */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_id")
    private Long notificationId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id", nullable = false)
    private User actor;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 40, nullable = false)
    private NotificationType type;

    @Column(name = "reservation_id")
    private Long reservationId;

    @Column(name = "recurring_reservation_id")
    private Long recurringReservationId;

    /** When the class starts: a snapshot, because the reservation may not exist anymore. */
    @Column(name = "class_time", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime classTime;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime createdAt;

    @Column(name = "read_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime readAt;

    protected Notification() {
        // For Hibernate.
    }

    /** A new, unread notification about a single reservation. */
    public Notification(final User recipient, final User actor, final NotificationType type,
                        final Reservation reservation) {
        this(recipient, actor, type, reservation.getReservationId(), null, reservation.getTimeStart());
    }

    /** A new, unread notification about a whole recurring series, referring to its first class. */
    public Notification(final User recipient, final User actor, final NotificationType type,
                        final RecurringReservation recurringReservation) {
        this(recipient, actor, type, null, recurringReservation.getRecurringReservationId(),
                recurringReservation.getFirstClassStartInstant());
    }

    /** A new, unread notification about one class of a recurring series, starting at {@code classTime}. */
    public Notification(final User recipient, final User actor, final NotificationType type,
                        final RecurringReservation recurringReservation, final OffsetDateTime classTime) {
        this(recipient, actor, type, null, recurringReservation.getRecurringReservationId(), classTime);
    }

    /** A new, unread notification about a class that is not a reservation anymore (one that ended). */
    public Notification(final User recipient, final User actor, final NotificationType type,
                        final OffsetDateTime classTime) {
        this(recipient, actor, type, null, null, classTime);
    }

    /** A new, unread notification that is not about any class (a review). */
    public Notification(final User recipient, final User actor, final NotificationType type) {
        this(recipient, actor, type, null, null, null);
    }

    private Notification(final User recipient, final User actor, final NotificationType type,
                         final Long reservationId, final Long recurringReservationId,
                         final OffsetDateTime classTime) {
        this.recipient = recipient;
        this.actor = actor;
        this.type = type;
        this.reservationId = reservationId;
        this.recurringReservationId = recurringReservationId;
        this.classTime = classTime;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getNotificationId() {
        return notificationId;
    }

    public User getRecipient() {
        return recipient;
    }

    public User getActor() {
        return actor;
    }

    public NotificationType getType() {
        return type;
    }

    public Long getReservationId() {
        return reservationId;
    }

    public Long getRecurringReservationId() {
        return recurringReservationId;
    }

    public OffsetDateTime getClassTime() {
        return classTime;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getReadAt() {
        return readAt;
    }

    /** Whether it is about a recurring series: the view words those differently. */
    public boolean isRecurring() {
        return recurringReservationId != null;
    }

    public boolean isRead() {
        return readAt != null;
    }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Notification)) return false;
        return Objects.equals(getNotificationId(), ((Notification) o).getNotificationId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getNotificationId());
    }
}
