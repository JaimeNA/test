package ar.edu.itba.paw.services;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.User;

public interface VerificationTokenService {
    
    void createVerificationTokenForUser(final User user);

    void delete(final Long tokenId);

    Token findByToken(final String token);

}