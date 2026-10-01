package ar.edu.itba.paw.model.exceptions;

public class InvalidVerificationTokenException extends RuntimeException  {
    public InvalidVerificationTokenException() {
        super("El token que esta intentando usar es invalido");
    }

}
