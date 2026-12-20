package ar.edu.itba.paw.persistence;

import java.util.Optional;
import java.time.Instant;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.model.User;

public interface TokenDao {
    Token createToken(final User user, final String token, final TokenType type, final Instant expirationDate);

    void delete(final long tokenId);

    Optional<Token> findByToken(final String token);
}