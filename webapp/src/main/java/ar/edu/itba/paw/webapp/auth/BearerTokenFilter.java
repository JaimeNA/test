package ar.edu.itba.paw.webapp.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.stereotype.Component;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.core.HttpHeaders;
import java.io.IOException;

@Component
public class BearerTokenFilter extends OncePerRequestFilter {

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Autowired
    private PawUserDetailsService userDetailsService;
    
    @Autowired
    private AuthenticationEntryPoint entryPoint;

    private static final String PREFIX = "Bearer ";

    private static final Logger LOGGER = LoggerFactory.getLogger(BearerTokenFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // Log request details
        LOGGER.debug("Processing request {} {}", request.getMethod(), request.getRequestURI());

        // Get authorization header and validate
        final String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(PREFIX)) {
            LOGGER.debug("No authorization header or header does not start with prefix");
            chain.doFilter(request, response);   // anonymous or Basic: idc
            return;
        }

        try {
            final Claims claims = jwtTokenUtil.parse(header.substring(PREFIX.length()).trim());

            // Check the claim type, if it's ACCESS or REFRESH. Nice to meet you, what could you be?
            final PawUserDetails user = jwtTokenUtil.typeOf(claims) == JwtTokenUtil.TokenType.ACCESS
                    ? jwtTokenUtil.principalOf(claims) // ACCESS
                    : authenticateWithRefreshToken(claims, response); // REFRESH

            // Create authentication and set it on the spring security context
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));

            LOGGER.debug("Authentication created for user: {}", user.getUsername());
        } catch (JwtException | IllegalArgumentException | AuthenticationException e) {
            SecurityContextHolder.clearContext();
            entryPoint.commence(request, response, new BadCredentialsException("invalid token", e));
            return;
        }

        chain.doFilter(request, response);   // Outside the try on purpose
    }

    private PawUserDetails authenticateWithRefreshToken(Claims claims, HttpServletResponse response) {
        final PawUserDetails user = userDetailsService.loadById(Long.parseLong(claims.getSubject()));
        jwtTokenUtil.issueTokens(response, user);
        return user;
    }
}
