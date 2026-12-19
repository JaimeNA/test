package ar.edu.itba.paw.webapp.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Login is not an endpoint: any request carrying "Authorization: Basic" authenticates, and the
 * response carries the token pair. Spring decodes the base64 and calls the entry point on failure.
 */
public class TokenIssuingBasicFilter extends BasicAuthenticationFilter {

    private final JwtService jwtService;

    public TokenIssuingBasicFilter(AuthenticationManager authenticationManager,
                                   AuthenticationEntryPoint entryPoint,
                                   JwtService jwtService) {
        super(authenticationManager, entryPoint);
        this.jwtService = jwtService;
    }

    @Override
    protected void onSuccessfulAuthentication(HttpServletRequest request,
                                              HttpServletResponse response,
                                              Authentication authResult) {
        jwtService.issueTokens(response, (PawUserDetails) authResult.getPrincipal());
    }
}
