package ar.edu.itba.paw.model.exceptions;

/** The current password given for a password change doesn't match. */
public class IncorrectPasswordException extends RuntimeException {

    private final long userId;

    public IncorrectPasswordException(final long userId) {
        super("Current password does not match for user id " + userId);
        this.userId = userId;
    }

    public long getUserId() {
        return userId;
    }
}
