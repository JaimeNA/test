package ar.edu.itba.paw.persistence;

import java.time.Instant;
import java.time.Duration;
import java.util.Optional;
import java.sql.Timestamp;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Token;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@Rollback
@Transactional
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
public class VerificationTokenJdbcDaoTest {

    private static final int EXPIRATION = 60 * 24;

    @Autowired
    private VerificationTokenJdbcDao verificationTokenDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long userId;
    private String tkn;
    private Instant expirationDate;

    @BeforeEach
    public void setUp() {
        userId = jdbcTemplate.getJdbcOperations().queryForObject(
            "INSERT INTO users (email, password, name) VALUES ('user@test.com', 'pass', 'User') CALL IDENTITY()",
            Long.class
        );

        tkn = UUID.randomUUID().toString();
        expirationDate = Instant.now().plus(Duration.ofMinutes(EXPIRATION));

        // Truncate it so that the precision lost doesn't make the tests fail
        expirationDate = expirationDate.truncatedTo(java.time.temporal.ChronoUnit.MICROS);

    }

    @Test
    public void testCreateVerificationToken() {
        // Arrange: the user from @BeforeEach has no token yet

        // Act
        final Token token = verificationTokenDao.createToken(userId, tkn, expirationDate);

        // Assert
        Assertions.assertNotNull(token);
        Assertions.assertEquals(expirationDate, token.getExpirationDate());
        Assertions.assertEquals(tkn, token.getToken());
        Assertions.assertEquals(1, JdbcTestUtils.countRowsInTable(jdbcTemplate.getJdbcTemplate(), "verification_tokens"));
    }

    @Test
    public void testFindByUserId() {
        // Arrange
        insertToken(userId, tkn, expirationDate);

        // Act
        final Optional<Token> result = verificationTokenDao.findByUserId(userId);

        // Assert
        Assertions.assertTrue(result.isPresent());
        Assertions.assertEquals(expirationDate, result.get().getExpirationDate());
        Assertions.assertEquals(tkn, result.get().getToken());
    }

    @Test
    public void testFindByToken() {
        // Arrange
        insertToken(userId, tkn, expirationDate);

        // Act
        final Optional<Token> result = verificationTokenDao.findByToken(tkn);

        // Assert
        Assertions.assertTrue(result.isPresent());
        Assertions.assertEquals(expirationDate, result.get().getExpirationDate());
        Assertions.assertEquals(userId, result.get().getUserId());
    }

    private void insertToken(final long ownerId, final String token, final Instant expiresAt) {
        jdbcTemplate.getJdbcOperations().update(
            "INSERT INTO verification_tokens (user_id, token, expiration_date) VALUES (?, ?, ?)",
            ownerId, token, Timestamp.from(expiresAt)
        );
    }

}
