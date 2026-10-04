package ar.edu.itba.paw.model.exceptions;

/** There is no user with that email, or with that id. */
public class UserNotFoundException extends RuntimeException {

    private final String email;
    private final Long userId;

    public UserNotFoundException(final String email) {
        super("No existe un usuario con email " + email);
        this.email = email;
        this.userId = null;
    }

    public UserNotFoundException(final long userId) {
        super("No existe un usuario con id " + userId);
        this.email = null;
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public Long getUserId() {
        return userId;
    }
}
