package ar.edu.itba.paw.webapp.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.core.io.Resource;
import org.springframework.util.FileCopyUtils;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.toList;

/**
 * Builds and parses the JWTs. Knows nothing about Spring Security filters.
 * The signing key comes from an external property and has no default.
 */
@Component
public class JwtTokenUtil {

    public static final String ACCESS_HEADER = "X-Access-Token";
    public static final String REFRESH_HEADER = "X-Refresh-Token";

    public enum TokenType { ACCESS, REFRESH }

    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_SELF = "self";
    private static final String CLAIM_ROLES = "roles";

    private static final Duration ACCESS_TTL = Duration.ofMinutes(5);
    private static final Duration REFRESH_TTL = Duration.ofDays(15);

    // Keep in sync with the @Path of the users resource: ideally share a single constant.
    private static final String USERS_PATH = "/api/users/";

    private final SecretKey key;
    private final String baseUrl;

    public JwtTokenUtil(@Value("classpath:jwt.key") Resource jwtKeyResource,
                        @Value("${app.base-url}") String baseUrl) throws IOException {
        final String secret = FileCopyUtils.copyToString(
                new InputStreamReader(jwtKeyResource.getInputStream(), StandardCharsets.UTF_8)).trim();
                
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.baseUrl = baseUrl;
    }

    /** Sets a fresh pair on the response. Only called on login and when a refresh token is used. */
    public void issueTokens(HttpServletResponse response, PawUserDetails user) {
        response.setHeader(ACCESS_HEADER, createAccessToken(user));
        response.setHeader(REFRESH_HEADER, createRefreshToken(user));
    }

    private String createRefreshToken(PawUserDetails user) {
        return base(user, REFRESH_TTL, TokenType.REFRESH).compact();
    }

    private String createAccessToken(PawUserDetails user) {
        return base(user, ACCESS_TTL, TokenType.ACCESS)
                .claim(CLAIM_SELF, baseUrl + USERS_PATH + user.getId())
                .claim(CLAIM_ROLES, user.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority).collect(toList()))
                .compact();
    }

    private JwtBuilder base(PawUserDetails user, Duration ttl, TokenType type) {
        final Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(String.valueOf(user.getId()))
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(ttl)))
                .claim(CLAIM_TYPE, type.name())
                .signWith(key);
    }

    /** Verifies signature and expiry. Throws a JwtException if anything is wrong. */
    public Claims parse(String token) {
        return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
    }

    public TokenType typeOf(Claims claims) {
        final String type = claims.get(CLAIM_TYPE, String.class);
        if (type == null) {
            throw new MalformedJwtException("missing token type");
        }
        return TokenType.valueOf(type);
    }

    /** Access token to principal, without touching the database. */
    public PawUserDetails principalOf(Claims accessClaims) {
        final List<?> roles = accessClaims.get(CLAIM_ROLES, List.class);
        if (roles == null) {
            throw new MalformedJwtException("missing roles");
        }
        final List<GrantedAuthority> authorities = new ArrayList<>();
        for (Object role : roles) {
            authorities.add(new SimpleGrantedAuthority((String) role));
        }
        return PawUserDetails.fromToken(Long.parseLong(accessClaims.getSubject()), authorities);
    }

}