package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.User;

public interface PasswordTokenService {
    /**
     * Creates a password reset token for the account with this email and mails
     * it. If no account uses that email it does nothing, without failing.
     */
    void createPasswordResetTokenForUser(final String email);
    
    void delete(final Long tokenId);

    boolean isValidPasswordResetToken(String token);

    Token findByUserId(final Long userId);
    Token findByToken(final String token);

}