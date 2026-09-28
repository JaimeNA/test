package ar.edu.itba.paw.model.exceptions;

/** The requested span starts before the current moment. */
public class InvalidVerificationTokenException extends RuntimeException  {
    public InvalidVerificationTokenException() {
        super("El token que esta intentando usar es invalido");
    }

}
