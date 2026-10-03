package ar.edu.itba.paw.services;

import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.exceptions.InvalidVerificationTokenException;
import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.VerificationTokenDao;

@Service
public class VerificationTokenServiceImpl implements VerificationTokenService {

    private static final int EXPIRATION = 60 * 24;
 
    private final VerificationTokenDao verificationTokenDao;

    private final EmailService emailService;

    private final AfterCommitMailSender afterCommitMailSender;

    @Autowired
    public VerificationTokenServiceImpl(
        final VerificationTokenDao verificationTokenDao,
        final EmailService emailService,
        final AfterCommitMailSender afterCommitMailSender
            ) {
        this.verificationTokenDao = verificationTokenDao;
        this.emailService = emailService;
        this.afterCommitMailSender = afterCommitMailSender;
    }

    private boolean isTokenExpired(Token verificationToken) {
        return verificationToken.getExpirationDate().isBefore(Instant.now());
    }

    @Override
    @Transactional
    public void createVerificationTokenForUser(final User user) {

        final String token = UUID.randomUUID().toString();

        Instant expiryDate = Instant.now().plus(Duration.ofMinutes(EXPIRATION));

        verificationTokenDao.createToken(user.getUserId(), token, expiryDate);

        afterCommitMailSender.sendAfterCommit(() -> emailService.sendVerificationEmail(
                user,
                token
            ));

    }

    @Override
    @Transactional
    public void delete(final Long tokenId) {
        verificationTokenDao.delete(tokenId);
    }

    @Override
    @Transactional(readOnly = true)
    public Token findByToken(final String token) {
        return verificationTokenDao.findByToken(token)
            .filter(t -> !isTokenExpired(t))
            .orElseThrow(() -> new InvalidVerificationTokenException(token));
    }
}