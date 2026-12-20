package ar.edu.itba.paw.webapp.form;

import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.User;

/** The notification switches of the logged-in user: {@code /profile/notifications}. */
public class NotificationPreferencesForm {

    private boolean reservations;
    private boolean cancellations;
    private boolean reminders;
    private boolean reviews;

    /** Prefilled with the principal's current switches, never another user's. */
    public static NotificationPreferencesForm of(final User currentUser) {
        final NotificationPreferences current = currentUser.getNotificationPreferences();
        final NotificationPreferencesForm form = new NotificationPreferencesForm();
        form.setReservations(current.isReservations());
        form.setCancellations(current.isCancellations());
        form.setReminders(current.isReminders());
        form.setReviews(current.isReviews());
        return form;
    }

    public NotificationPreferences toPreferences() {
        return new NotificationPreferences(reservations, cancellations, reminders, reviews);
    }

    public boolean isReservations() { return reservations; }
    public void setReservations(final boolean reservations) { this.reservations = reservations; }

    public boolean isCancellations() { return cancellations; }
    public void setCancellations(final boolean cancellations) { this.cancellations = cancellations; }

    public boolean isReminders() { return reminders; }
    public void setReminders(final boolean reminders) { this.reminders = reminders; }

    public boolean isReviews() { return reviews; }
    public void setReviews(final boolean reviews) { this.reviews = reviews; }
}
