package ar.edu.itba.paw.model;

import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Embeddable;

/**
 * Which categories of notifications a user wants: one switch each, covering
 * both the mail and the in-app notification. A value object: to change it,
 * replace it with a new one.
 */
@Embeddable
public class NotificationPreferences {

    @Column(name = "notify_reservations", nullable = false)
    private boolean reservations;

    @Column(name = "notify_cancellations", nullable = false)
    private boolean cancellations;

    @Column(name = "notify_reminders", nullable = false)
    private boolean reminders;

    @Column(name = "notify_reviews", nullable = false)
    private boolean reviews;

    protected NotificationPreferences() {
        // For Hibernate.
    }

    /** In the order of {@link NotificationCategory}. */
    public NotificationPreferences(final boolean reservations, final boolean cancellations,
                                   final boolean reminders, final boolean reviews) {
        this.reservations = reservations;
        this.cancellations = cancellations;
        this.reminders = reminders;
        this.reviews = reviews;
    }

    /** What every new account starts with. */
    public static NotificationPreferences allEnabled() {
        return new NotificationPreferences(true, true, true, true);
    }

    /** Whether a notification of {@code category} reaches the user; {@link NotificationCategory#ACCOUNT} always does. */
    public boolean allows(final NotificationCategory category) {
        return switch (category) {
            case RESERVATIONS -> reservations;
            case CANCELLATIONS -> cancellations;
            case REMINDERS -> reminders;
            case REVIEWS -> reviews;
            case ACCOUNT -> true;
        };
    }

    public boolean isReservations() { return reservations; }
    public boolean isCancellations() { return cancellations; }
    public boolean isReminders() { return reminders; }
    public boolean isReviews() { return reviews; }

    // A value object: equal when every switch is.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof NotificationPreferences)) return false;
        final NotificationPreferences other = (NotificationPreferences) o;
        return reservations == other.reservations && cancellations == other.cancellations
                && reminders == other.reminders && reviews == other.reviews;
    }

    @Override
    public int hashCode() {
        return Objects.hash(reservations, cancellations, reminders, reviews);
    }
}
