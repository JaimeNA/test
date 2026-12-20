package ar.edu.itba.paw.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.model.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class TokenJpaDaoTest {

    private static final String EMAIL = "token-owner@test.com";
    private static final String TOKEN = "new-token";
    private static final String OLD_TOKEN = "old-token";
    private static final Instant EXPIRATION = Instant.parse("2026-11-01T12:00:00Z");

    @Autowired
    private TokenJpaDao tokenDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    private long userId;

    @BeforeEach
    void insertUser() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", EMAIL, "Name", "es");
        userId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, EMAIL);
    }

    @Test
    void createTokenStoresEveryColumn() {
        // Arrange
        final User user = em.getReference(User.class, userId);

        // Act
        tokenDao.createToken(user, TOKEN, TokenType.VERIFICATION, EXPIRATION);

        // Assert
        em.flush();
        assertEquals(1, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM tokens WHERE user_id = ? AND token = ? AND type = ? AND expiration_date = ?",
                Integer.class, userId, TOKEN, TokenType.VERIFICATION.name(), Timestamp.from(EXPIRATION)));
    }

    /** A user holds one live token per type: asking for a new one invalidates the old link. */
    @Test
    void createTokenReplacesThePreviousTokenOfTheSameType() {
        // Arrange
        insertToken(OLD_TOKEN, TokenType.VERIFICATION);
        final User user = em.getReference(User.class, userId);

        // Act
        tokenDao.createToken(user, TOKEN, TokenType.VERIFICATION, EXPIRATION);

        // Assert
        em.flush();
        assertEquals(TOKEN, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT token FROM tokens WHERE user_id = ? AND type = ?",
                String.class, userId, TokenType.VERIFICATION.name()));
    }

    @Test
    void createTokenKeepsTheTokenOfTheOtherType() {
        // Arrange
        insertToken(OLD_TOKEN, TokenType.RESET_PASSWORD);
        final User user = em.getReference(User.class, userId);

        // Act
        tokenDao.createToken(user, TOKEN, TokenType.VERIFICATION, EXPIRATION);

        // Assert
        em.flush();
        assertEquals(1, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM tokens WHERE user_id = ? AND token = ? AND type = ?",
                Integer.class, userId, OLD_TOKEN, TokenType.RESET_PASSWORD.name()));
    }

    @Test
    void deleteRemovesTheToken() {
        // Arrange
        final long tokenId = insertToken(OLD_TOKEN, TokenType.RESET_PASSWORD);

        // Act
        tokenDao.delete(tokenId);

        // Assert
        em.flush();
        assertEquals(0, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM tokens WHERE token_id = ?", Integer.class, tokenId));
    }

    @Test
    void findByTokenMapsEveryColumn() {
        // Arrange
        final long tokenId = insertToken(OLD_TOKEN, TokenType.RESET_PASSWORD);

        // Act
        final Optional<Token> found = tokenDao.findByToken(OLD_TOKEN);

        // Assert
        final Token token = found.orElseThrow(AssertionError::new);
        assertEquals(tokenId, token.getTokenId());
        assertEquals(userId, token.getUserId());
        assertEquals(OLD_TOKEN, token.getToken());
        assertEquals(TokenType.RESET_PASSWORD, token.getType());
        assertEquals(EXPIRATION, token.getExpirationDate());
    }

    @Test
    void findByTokenIsEmptyForAnUnknownToken() {
        // Arrange: the user from @BeforeEach holds no tokens

        // Act
        final Optional<Token> found = tokenDao.findByToken("unknown-token");

        // Assert
        assertTrue(found.isEmpty());
    }

    private long insertToken(final String token, final TokenType type) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tokens (user_id, token, type, expiration_date) VALUES (?, ?, ?, ?)",
                userId, token, type.name(), Timestamp.from(EXPIRATION));
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT token_id FROM tokens WHERE token = ?", Long.class, token);
    }
}
