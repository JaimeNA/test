package ar.edu.itba.paw.model.exceptions;

public class NotificationNotFoundException extends RuntimeException {

    private final long notificationId;

    public NotificationNotFoundException(final long notificationId) {
        super("No notification with id " + notificationId);
        this.notificationId = notificationId;
    }

    public long getNotificationId() {
        return notificationId;
    }
}
