package ar.edu.itba.paw.model;

import java.time.Instant;

import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "tokens")
public class Token {
 
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "token_id")
    private Integer tokenId;

    @Column(nullable = false, unique = true)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private TokenType type;

    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Column(name = "expiration_date", nullable = false)
    private Instant expirationDate;

    Token() {
        // Just for Hibernate, we love you!
    }

    public Token(final Long userId, final String token, final TokenType type, final Instant expirationDate) {
        this.userId = userId != null ? userId.intValue() : null;
        this.token = token;
        this.type = type;
        this.expirationDate = expirationDate;
    }

    public Long getTokenId() {
        return tokenId != null ? tokenId.longValue() : null;
    }

    public Long getUserId() {
        return userId != null ? userId.longValue() : null;
    }

    public String getToken() {
        return token;
    }

    public TokenType getType() {
        return type;
    }

    public Instant getExpirationDate() {
        return expirationDate;
    }

    // Through the getter: on a lazy proxy only the getter answers with the id.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Token)) return false;
        final Token other = (Token) o;
        return Objects.equals(getTokenId(), other.getTokenId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getTokenId());
    }

}