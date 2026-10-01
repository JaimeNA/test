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
import ar.edu.itba.paw.persistence.PasswordTokenDao;
import ar.edu.itba.paw.model.exceptions.InvalidPasswordTokenException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
public class PasswordTokenServiceImplTest {

    private static final int EXPIRATION = 60 * 24;
    private static final String PASSWORD_TOKEN = "token";
 
    @InjectMocks
    private PasswordTokenServiceImpl passwordTokenService;

    @Mock
    private PasswordTokenDao passwordTokenDao;

    @Test
    public void testAcceptPasswordTokenWhenNotExpired() {
        // Arrange
        Token token = new Token(
            1L,
            1L,
            PASSWORD_TOKEN,
            Instant.now().plus(Duration.ofMinutes(EXPIRATION))
        );

        Mockito.when(passwordTokenDao.findByToken(PASSWORD_TOKEN)).thenReturn(Optional.of(token));

        // Act/Assert
        final Token result = passwordTokenService.findByToken(PASSWORD_TOKEN);
    
        // Assert
        assertEquals(PASSWORD_TOKEN, result.getToken());
    }

    @Test
    public void testRejectPasswordTokenWhenExpired() {
        // Arrange
        Token token = new Token(
            1L,
            1L,
            PASSWORD_TOKEN,
            Instant.now().minus(Duration.ofMinutes(1))
        );

        Mockito.when(passwordTokenDao.findByToken(PASSWORD_TOKEN)).thenReturn(Optional.of(token));

        // Act/Assert
        final InvalidPasswordTokenException thrown = assertThrows(InvalidPasswordTokenException.class,
                () -> passwordTokenService.findByToken(PASSWORD_TOKEN));
    
        // Assert
        assertEquals(PASSWORD_TOKEN, thrown.getToken());
    }

}