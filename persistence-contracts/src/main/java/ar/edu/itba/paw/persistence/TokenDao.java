package ar.edu.itba.paw.persistence;

import java.util.Optional;
import java.time.Instant;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;

public interface TokenDao {
    Token createToken(final Long userId, final String token, final TokenType type, final Instant expirationDate);

    void delete(final Long tokenId);

    Optional<Token> findByToken(final String token);
}