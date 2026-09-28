package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.User;

public interface VerificationTokenService {
    
    void createVerificationTokenForUser(final User user);

    void delete(final Long tokenId);

    Optional<Token> findByUserId(final Long userId);
    Optional<Token> findByToken(final String token);

}