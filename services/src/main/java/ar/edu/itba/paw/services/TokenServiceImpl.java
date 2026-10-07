package ar.edu.itba.paw.services;

import java.util.Optional;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.exceptions.InvalidTokenException;
import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.TokenDao;

@Service
public class TokenServiceImpl implements TokenService {

    private static final int EXPIRATION = 60 * 24;
 
    private final TokenDao tokenDao;

    private final EmailService emailService;

    private final UserService userService;

    @Autowired
    public TokenServiceImpl(
        final TokenDao tokenDao,
        final EmailService emailService,
        final UserService userService
        ) {
        this.tokenDao = tokenDao;
        this.emailService = emailService;
        this.userService = userService;
    }

    private boolean isTokenExpired(Token token) {
        return token.getExpirationDate().isBefore(Instant.now());
    }

    @Override
    @Transactional
    public void createTokenForUser(final String email, final TokenType type) {
        // An email with no account is not an error: the caller answers the
        // same either way, so a reset request does not reveal whether it exists.
        final Optional<User> maybeUser = userService.findByEmail(email);
        if (!maybeUser.isPresent()) {
            return;
        }
        final User user = maybeUser.get();

        final String token = UUID.randomUUID().toString();

        Instant expiryDate = Instant.now().plus(Duration.ofMinutes(EXPIRATION));

        tokenDao.createToken(user.getUserId(), token, type, expiryDate);

        switch(type) {
            case TokenType.RESET_PASSWORD:
                emailService.sendChangePasswordEmail(user, token);
                break;
            case TokenType.VERIFICATION:
                emailService.sendVerificationEmail(user, token);
                break;
        };
    }

    @Override
    @Transactional
    public void createTokenForUser(final User user, final TokenType type) {

        final String token = UUID.randomUUID().toString();

        Instant expiryDate = Instant.now().plus(Duration.ofMinutes(EXPIRATION));

        tokenDao.createToken(user.getUserId(), token, type, expiryDate);

        switch(type) {
            case TokenType.RESET_PASSWORD:
                emailService.sendChangePasswordEmail(user, token);
                break;
            case TokenType.VERIFICATION:
                emailService.sendVerificationEmail(user, token);
                break;
        };
    }

    @Override
    @Transactional
    public void delete(final Long tokenId) {
        tokenDao.delete(tokenId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isValidToken(String token) {
        final Optional<Token> tokenOpt = tokenDao.findByToken(token);

        if (!tokenOpt.isPresent())
            return false;

        final Token tkn = tokenOpt.get();
        return !isTokenExpired(tkn);
    }

    @Override
    @Transactional(readOnly = true)
    public Token findByToken(final String token) {
        return tokenDao.findByToken(token)
            .filter(t -> !isTokenExpired(t))
            .orElseThrow(() -> new InvalidTokenException(token));
    }
}