package ar.edu.itba.paw.model;

/**
 * What happened, from the point of view of whoever is told about it. The
 * text is not stored: the view writes it from the type, in the viewer's
 * language. The "by role" pairs (student / tutor) exist so that both the text
 * and the page the notification leads to follow from the type alone.
 */
public enum NotificationType {
    RESERVATION_REQUESTED(NotificationCategory.RESERVATIONS),
    RESERVATION_CONFIRMED(NotificationCategory.RESERVATIONS),
    RESERVATION_REJECTED(NotificationCategory.CANCELLATIONS),
    RESERVATION_CANCELLED_BY_TUTOR(NotificationCategory.CANCELLATIONS),
    RESERVATION_CANCELLED_BY_STUDENT(NotificationCategory.CANCELLATIONS),
    RESERVATION_REMINDER_STUDENT(NotificationCategory.REMINDERS),
    RESERVATION_REMINDER_TUTOR(NotificationCategory.REMINDERS),
    REQUEST_EXPIRED_STUDENT(NotificationCategory.RESERVATIONS),
    REQUEST_EXPIRED_TUTOR(NotificationCategory.RESERVATIONS),
    CLASS_COMPLETED_REVIEW(NotificationCategory.REVIEWS),
    REVIEW_RECEIVED(NotificationCategory.REVIEWS),
    MADE_ADMIN(NotificationCategory.ACCOUNT);

    private final NotificationCategory category;

    NotificationType(final NotificationCategory category) {
        this.category = category;
    }

    /** The switch that decides whether its recipient gets it. */
    public NotificationCategory getCategory() {
        return category;
    }
}
