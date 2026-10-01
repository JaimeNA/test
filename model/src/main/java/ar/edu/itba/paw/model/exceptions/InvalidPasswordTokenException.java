package ar.edu.itba.paw.model.exceptions;

public class InvalidPasswordTokenException extends RuntimeException  {
    public InvalidPasswordTokenException() {
        super("El token que esta intentando usar es invalido");
    }

}
