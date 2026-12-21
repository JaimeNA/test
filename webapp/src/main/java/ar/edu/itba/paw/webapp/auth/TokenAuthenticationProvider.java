package ar.edu.itba.paw.webapp.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.TokenService;
import ar.edu.itba.paw.services.UserService;

@Component
public class TokenAuthenticationProvider implements AuthenticationProvider {

    @Autowired
    private PawUserDetailsService userDetailsService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserService userService;

    @Override
    public Authentication authenticate(final Authentication authentication) {
        final String code = String.valueOf(authentication.getCredentials());

        final User user = userService.findByEmail(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        final Token token = tokenService.findByToken(code)
                .filter(t -> t.getUserId() == user.getUserId())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (token.getType() == TokenType.VERIFICATION) {
            userService.verify(token.getToken());                     // Verifies user and deletes the token
        } else {
            tokenService.delete(token.getTokenId());      // RESET_PASSWORD token, can only be used once
        }

        final PawUserDetails details =
                (PawUserDetails) userDetailsService.loadUserByUsername(authentication.getName());
        return new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
    }

    @Override
    public boolean supports(final Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
    }
}