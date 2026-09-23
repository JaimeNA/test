package ar.edu.itba.paw.model.exceptions;

/** El usuario ya publicó un perfil de tutor: no se puede publicar dos veces. */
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
