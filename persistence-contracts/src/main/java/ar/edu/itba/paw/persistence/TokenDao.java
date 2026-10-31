package ar.edu.itba.paw.persistence;

import java.util.Optional;
import java.time.Instant;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;

public interface TokenDao {
    Token createToken(final long userId, final String token, final TokenType type, final Instant expirationDate);

    void delete(final long tokenId);

    Optional<Token> findByToken(final String token);
}