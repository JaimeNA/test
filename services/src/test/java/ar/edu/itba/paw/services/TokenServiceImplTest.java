package ar.edu.itba.paw.services;

import java.util.Optional;
import java.time.Instant;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.persistence.TokenDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
public class TokenServiceImplTest {

    private static final int EXPIRATION = 60 * 24;
    private static final String TOKEN = "token";
 
    @InjectMocks
    private TokenServiceImpl tokenService;

    @Mock
    private TokenDao tokenDao;

    @Test
    public void testAcceptTokenWhenNotExpired() {
        // Arrange
        Token token = new Token(
            1L,
            TOKEN,
            TokenType.VERIFICATION,
            Instant.now().plus(Duration.ofMinutes(EXPIRATION))
        );

        Mockito.when(tokenDao.findByToken(TOKEN)).thenReturn(Optional.of(token));

        // Act/Assert
        final Optional<Token> result = tokenService.findByToken(TOKEN);
    
        // Assert
        assertTrue(result.isPresent());
        assertEquals(TOKEN, result.get().getToken());
    }

    @Test
    public void testRejectTokenWhenExpired() {
        // Arrange
        Token token = new Token(
            1L,
            TOKEN,
            TokenType.VERIFICATION,
            Instant.now().minus(Duration.ofMinutes(1))
        );

        Mockito.when(tokenDao.findByToken(TOKEN)).thenReturn(Optional.of(token));

        // Act/Assert
        final Optional<Token> result = tokenService.findByToken(TOKEN);
    
        // Assert
        assertFalse(result.isPresent());
    }

}