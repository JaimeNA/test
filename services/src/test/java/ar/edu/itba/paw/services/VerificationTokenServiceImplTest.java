package ar.edu.itba.paw.services;

import java.util.Optional;
import java.time.Instant;
import java.time.Duration;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.persistence.VerificationTokenDao;
import ar.edu.itba.paw.model.exceptions.InvalidVerificationTokenException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
public class VerificationTokenServiceImplTest {

    private static final int EXPIRATION = 60 * 24;
    private static final long TOKEN_ID = 1L;
    private static final long USER_ID = 1L;
    private static final String TOKEN_VALUE = "token";

    @InjectMocks
    private VerificationTokenServiceImpl verificationTokenService;

    @Mock
    private VerificationTokenDao verificationTokenDao;

    private static Token tokenExpiringIn(final Duration duration) {
        return new Token(TOKEN_ID, USER_ID, TOKEN_VALUE, Instant.now().plus(duration));
    }

    @Test
    public void testFindByTokenReturnsTokenWhenNotExpired() {
        // Arrange
        Token token = tokenExpiringIn(Duration.ofMinutes(EXPIRATION));
        Mockito.when(verificationTokenDao.findByToken(TOKEN_VALUE)).thenReturn(Optional.of(token));

        // Act
        Token result = verificationTokenService.findByToken(TOKEN_VALUE);

        // Assert
        assertEquals(token, result);
    }

    @Test
    public void testFindByTokenReturnsEmptyWhenExpired() {
        // Arrange
        Token token = tokenExpiringIn(Duration.ofMinutes(-1));
        Mockito.when(verificationTokenDao.findByToken(TOKEN_VALUE)).thenReturn(Optional.of(token));

        // Act
        final InvalidVerificationTokenException thrown = assertThrows(InvalidVerificationTokenException.class,
                () -> verificationTokenService.findByToken(TOKEN_VALUE));
    
        // Assert
        assertEquals(TOKEN_VALUE, thrown.getToken());
    }

    @Test
    public void testFindByTokenThrowsWhenTokenDoesNotExist() {
        // Arrange
        Mockito.when(verificationTokenDao.findByToken(TOKEN_VALUE)).thenReturn(Optional.empty());

        // Act
        final InvalidVerificationTokenException thrown = assertThrows(InvalidVerificationTokenException.class,
                () -> verificationTokenService.findByToken(TOKEN_VALUE));
    
        // Assert
        assertEquals(TOKEN_VALUE, thrown.getToken());
    }

    // findByUserId

    @Test
    public void testFindByUserIdReturnsTheUsersToken() {
        // Arrange
        Token token = tokenExpiringIn(Duration.ofMinutes(EXPIRATION));
        Mockito.when(verificationTokenDao.findByUserId(USER_ID)).thenReturn(Optional.of(token));

        // Act
        Token result = verificationTokenService.findByUserId(USER_ID);

        // Assert
        Assertions.assertEquals(token, result);
    }

    @Test
    public void testFindByUserIdThrowsWhenUserHasNoToken() {
        // Arrange
        Mockito.when(verificationTokenDao.findByUserId(USER_ID)).thenReturn(Optional.empty());

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> verificationTokenService.findByUserId(USER_ID));
    
        // Assert
        assertEquals(USER_ID, thrown.getUserId());
    }


}
