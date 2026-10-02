package ar.edu.itba.paw.model.exceptions;

public class InvalidPasswordTokenException extends RuntimeException  {

    private final String token;

    public InvalidPasswordTokenException(final String token) {
        super("El token que esta intentando usar es invalido");

        this.token = token;
    }

    public String getToken() {
        return token;
    }
}
