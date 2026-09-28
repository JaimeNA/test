package ar.edu.itba.paw.model.exceptions;

/** The requested span starts before the current moment. */
public class InvalidTokenException extends RuntimeException  {
    public InvalidTokenException() {
        super("El token que esta intentando usar es invalido");
    }

}
