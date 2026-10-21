package ar.edu.itba.paw.services;

import java.util.Optional;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.model.User;

public interface TokenService {
    /**
     * Creates a  token for the account with this email and mails
     * it. If no account uses that email it does nothing, without failing.
     */
    void createTokenForUser(final String email, final TokenType type);
    void createTokenForUser(final User user, final TokenType type);
    
    void delete(final Long tokenId);

    boolean isValidToken(String token);

    Optional<Token> findByToken(final String token);

}