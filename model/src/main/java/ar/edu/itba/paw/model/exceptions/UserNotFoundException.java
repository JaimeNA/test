package ar.edu.itba.paw.model.exceptions;

/** No hay usuario con ese email. */
public class UserNotFoundException extends RuntimeException {

    private final String email;

    public UserNotFoundException(final String email) {
        super("No existe un usuario con email " + email);
        this.email = email;
    }

    public String getEmail() {
        return email;
    }
}
