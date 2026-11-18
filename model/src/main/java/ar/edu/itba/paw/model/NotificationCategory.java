package ar.edu.itba.paw.model;

/**
 * The groups a user turns notifications on and off by. One switch per group
 * silences both the mail and the in-app notification. {@link #ACCOUNT} is not
 * a choice: what it covers is always delivered.
 */
public enum NotificationCategory {
    RESERVATIONS,
    CANCELLATIONS,
    REMINDERS,
    REVIEWS,
    ACCOUNT
}
