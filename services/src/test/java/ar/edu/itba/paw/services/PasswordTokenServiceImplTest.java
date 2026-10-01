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

@ExtendWith(MockitoExtension.class)
public class PasswordTokenServiceImplTest {

    private static final int EXPIRATION = 60 * 24;
 
    @InjectMocks
    private PasswordTokenServiceImpl passwordTokenService;

    @Mock
    private PasswordTokenDao passwordTokenDao;

    @Test
    public void testAcceptPasswordTokenWhenNotExpired() {
        Token token = new Token(
            1L,
            1L,
            "token",
            Instant.now().plus(Duration.ofMinutes(EXPIRATION))
        );

        Mockito.when(passwordTokenDao.findByToken("token")).thenReturn(Optional.of(token));

        Optional<Token> result = passwordTokenService.findByToken("token");

        Assertions.assertTrue(result.isPresent());
    }

    @Test
    public void testRejectPasswordTokenWhenExpired() {
        Token token = new Token(
            1L,
            1L,
            "token",
            Instant.now().minus(Duration.ofMinutes(1))
        );

        Mockito.when(passwordTokenDao.findByToken("token")).thenReturn(Optional.of(token));

        Optional<Token> result = passwordTokenService.findByToken("token");

        Assertions.assertFalse(result.isPresent());
    }

}