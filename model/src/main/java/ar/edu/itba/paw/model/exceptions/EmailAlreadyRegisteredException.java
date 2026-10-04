package ar.edu.itba.paw.model.exceptions;

/**
 * There is already an account with that email. It carries the email as its own
 * field: whoever catches it does not have to parse the message or re-read the
 * request.
 */
public class EmailAlreadyRegisteredException extends RuntimeException {

    private final String email;

    public EmailAlreadyRegisteredException(final String email) {
        super("Ya existe un usuario con el email indicado");
        this.email = email;
    }

    public String getEmail() {
        return email;
    }
}
