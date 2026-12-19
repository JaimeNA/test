package ar.edu.itba.paw.webapp.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.core.HttpHeaders;
import java.io.IOException;

public class BearerTokenFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final PawUserDetailsService userDetailsService;
    private final AuthenticationEntryPoint entryPoint;

    public BearerTokenFilter(JwtService jwtService,
                             PawUserDetailsService userDetailsService,
                             AuthenticationEntryPoint entryPoint) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        final String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(PREFIX)) {
            chain.doFilter(request, response);   // anonymous or Basic: not this filter's business
            return;
        }

        try {
            final Claims claims = jwtService.parse(header.substring(PREFIX.length()).trim());
            final PawUserDetails user = jwtService.typeOf(claims) == JwtService.TokenType.ACCESS
                    ? jwtService.principalOf(claims)
                    : authenticateWithRefreshToken(claims, response);

            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
        } catch (JwtException | IllegalArgumentException | AuthenticationException e) {
            SecurityContextHolder.clearContext();
            entryPoint.commence(request, response, new BadCredentialsException("invalid token", e));
            return;
        }

        chain.doFilter(request, response);   // outside the try on purpose
    }

    private PawUserDetails authenticateWithRefreshToken(Claims claims, HttpServletResponse response) {
        final PawUserDetails user = userDetailsService.loadById(Long.parseLong(claims.getSubject()));
        // users.enabled means "email verified" in this model, and an unverified account may
        // refresh (it just holds the UNVERIFIED authority). If you add a block flag, check it here.
        if (!jwtService.matchesPassword(claims, user)) {
            throw new BadCredentialsException("refresh token is no longer valid");
        }
        jwtService.issueTokens(response, user);
        return user;
    }
}
