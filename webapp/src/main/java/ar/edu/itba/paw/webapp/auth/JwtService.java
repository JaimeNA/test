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

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.servlet.http.HttpServletResponse;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.toList;

/**
 * Builds and parses the JWTs. Knows nothing about Spring Security filters.
 * The signing key comes from an external property and has no default.
 */
@Component
public class JwtService {

    public static final String ACCESS_HEADER = "X-Access-Token";
    public static final String REFRESH_HEADER = "X-Refresh-Token";

    public enum TokenType { ACCESS, REFRESH }

    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_SELF = "self";
    private static final String CLAIM_ROLES = "roles";
    private static final String CLAIM_PASSWORD = "pwd";

    private static final Duration ACCESS_TTL = Duration.ofMinutes(5);
    private static final Duration REFRESH_TTL = Duration.ofDays(15);

    // Keep in sync with the @Path of the users resource: ideally share a single constant.
    private static final String USERS_PATH = "/api/users/";

    private final SecretKey key;
    private final String baseUrl;

    public JwtService(@Value("${jwt.secret}") String base64Secret,
                      @Value("${app.base-url}") String baseUrl) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
        this.baseUrl = baseUrl;
    }

    /** Sets a fresh pair on the response. Only called on login and when a refresh token is used. */
    public void issueTokens(HttpServletResponse response, PawUserDetails user) {
        response.setHeader(ACCESS_HEADER, createAccessToken(user));
        response.setHeader(REFRESH_HEADER, createRefreshToken(user));
    }

    private String createAccessToken(PawUserDetails user) {
        return base(user, ACCESS_TTL, TokenType.ACCESS)
                .claim(CLAIM_SELF, baseUrl + USERS_PATH + user.getId())
                .claim(CLAIM_ROLES, user.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority).collect(toList()))
                .compact();
    }

    private String createRefreshToken(PawUserDetails user) {
        return base(user, REFRESH_TTL, TokenType.REFRESH)
                .claim(CLAIM_PASSWORD, fingerprint(user.getPassword()))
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

    /** A password change invalidates the refresh tokens issued before it, with no extra column. */
    public boolean matchesPassword(Claims refreshClaims, PawUserDetails user) {
        final String expected = refreshClaims.get(CLAIM_PASSWORD, String.class);
        return expected != null && MessageDigest.isEqual(
                expected.getBytes(UTF_8), fingerprint(user.getPassword()).getBytes(UTF_8));
    }

    /** HMAC of the password hash: changes with the password and reveals nothing about it. */
    private String fingerprint(String passwordHash) {
        try {
            final Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            final byte[] digest = mac.doFinal(passwordHash.getBytes(UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(Arrays.copyOf(digest, 8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}