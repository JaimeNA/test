package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Optional;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.InvalidPasswordTokenException;
import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.PasswordTokenDao;

@Service
public class PasswordTokenServiceImpl implements PasswordTokenService {

    private static final int EXPIRATION = 60 * 24;
 
    private final PasswordTokenDao passwordTokenDao;

    private final EmailService emailService;

    private final UserService userService;

    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public PasswordTokenServiceImpl(
        final PasswordTokenDao passwordTokenDao,
        final EmailService emailService,
        final UserService userService,
        final ApplicationEventPublisher eventPublisher
        ) {
        this.passwordTokenDao = passwordTokenDao;
        this.emailService = emailService;
        this.userService = userService;
        this.eventPublisher = eventPublisher;
    }

    private boolean isTokenExpired(Token passToken) {
        return passToken.getExpirationDate().isBefore(Instant.now());
    }

    @Override
    @Transactional
    public void createPasswordResetTokenForUser(final String email) {
        // An email with no account is not an error: the caller answers the
        // same either way, so a reset request does not reveal whether it exists.
        final Optional<User> maybeUser = userService.findByEmail(email);
        if (!maybeUser.isPresent()) {
            return;
        }
        final User user = maybeUser.get();

        final String token = UUID.randomUUID().toString();

        Instant expiryDate = Instant.now().plus(Duration.ofMinutes(EXPIRATION));

        passwordTokenDao.createToken(user.getUserId(), token, expiryDate);

        eventPublisher.publishEvent(new AfterCommitMailEvent(() -> emailService.sendChangePasswordEmail(
                user,
                token
            )));
    }

    @Override
    @Transactional
    public void delete(final Long tokenId) {
        passwordTokenDao.delete(tokenId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isValidPasswordResetToken(String token) {
        final Optional<Token> passTokenOpt = passwordTokenDao.findByToken(token);

        if (!passTokenOpt.isPresent())
            return false;

        final Token passToken = passTokenOpt.get();
        return !isTokenExpired(passToken);
    }

    @Override
    @Transactional(readOnly = true)
    public Token findByUserId(final Long userId) {
        final Token token = passwordTokenDao.findByUserId(userId)
            .orElseThrow(() -> new UserNotFoundException(userId));

        if (isTokenExpired(token)) {
            throw new InvalidPasswordTokenException(token.getToken());
        }

		return token;
    }

    @Override
    @Transactional(readOnly = true)
    public Token findByToken(final String token) {
        return passwordTokenDao.findByToken(token)
            .filter(t -> !isTokenExpired(t))
            .orElseThrow(() -> new InvalidPasswordTokenException(token));
    }
}