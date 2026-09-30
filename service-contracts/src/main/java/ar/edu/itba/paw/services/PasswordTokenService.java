package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.models.Token;
import ar.edu.itba.paw.models.User;

public interface PasswordTokenService {
    void createPasswordResetTokenForUser(final String email);
    
    void delete(final Long tokenId);

    Optional<Token> findByUserId(final Long userId);
    Optional<Token> findByToken(final String token);

}