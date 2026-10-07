package ar.edu.itba.paw.model.exceptions;

/* 
 * Different class than InvalidTokenException in order to be able 
 * to catch the exception.
*/
public class InvalidTokenException extends RuntimeException  {

    private final String token;

    public InvalidTokenException(final String token) {
        super("El token que esta intentando usar es invalido");

        this.token = token;
    }

    public String getToken() {
        return token;
    }

}
