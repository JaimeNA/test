package ar.edu.itba.paw.model;

/**
 * What happened, from the point of view of whoever is told about it. The
 * text is not stored: the view writes it from the type, in the viewer's
 * language. The "by role" pairs (student / tutor) exist so that both the text
 * and the page the notification leads to follow from the type alone.
 */
public enum NotificationType {
    RESERVATION_REQUESTED,
    RESERVATION_CONFIRMED,
    RESERVATION_REJECTED,
    RESERVATION_CANCELLED_BY_TUTOR,
    RESERVATION_CANCELLED_BY_STUDENT,
    RESERVATION_REMINDER_STUDENT,
    RESERVATION_REMINDER_TUTOR,
    REQUEST_EXPIRED_STUDENT,
    REQUEST_EXPIRED_TUTOR,
    CLASS_COMPLETED_REVIEW,
    REVIEW_RECEIVED,
    MADE_ADMIN
}
