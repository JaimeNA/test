package ar.edu.itba.paw.model.exceptions;

/** The account is already verified, so there is no verification email to send. */
public class UserAlreadyVerifiedException extends RuntimeException {

    private final long userId;

    public UserAlreadyVerifiedException(final long userId) {
        super("User " + userId + " is already verified");
        this.userId = userId;
    }

    public long getUserId() {
        return userId;
    }
}
