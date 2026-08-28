package ar.edu.itba.paw.services.exceptions;

/**
 * Ya hay una cuenta con ese email. Lleva el email como campo propio: quien la
 * atrapa no tiene que parsear el mensaje ni volver a leer el request.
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
