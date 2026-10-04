package ar.edu.itba.paw.model.exceptions;

/** The user already published a tutor profile: it cannot be published twice. */
public class AlreadyTutorException extends RuntimeException {

    private final long userId;

    public AlreadyTutorException(final long userId) {
        super("El usuario " + userId + " ya tiene un perfil de tutor publicado");
        this.userId = userId;
    }

    public long getUserId() {
        return userId;
    }
}
