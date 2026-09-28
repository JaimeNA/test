package ar.edu.itba.paw.persistence;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

import ar.edu.itba.paw.model.Token;

public interface VerificationTokenDao {
    Token createToken(final Long userId, final String token, final Instant expirationDate);

    void delete(final Long tokenId);

    Optional<Token> findByUserId(final Long userId);
    Optional<Token> findByToken(final String token);
}