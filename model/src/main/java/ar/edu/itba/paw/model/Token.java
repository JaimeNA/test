package ar.edu.itba.paw.model;

import java.time.Instant;

import javax.persistence.Entity;
import javax.persistence.Inheritance;
import javax.persistence.InheritanceType;
import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.SequenceGenerator;
import javax.persistence.Enumerated;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.EnumType;

@Entity
@Table(name = "tokens")
public class Token {
 
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "tokens_token_id_seq")
    @SequenceGenerator(sequenceName = "tokens_token_id_seq", name = "tokens_token_id_seq", allocationSize = 1)
    @Column(name = "token_id")
    private Long tokenId;

    @Column(nullable = false, unique = true)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(name = "token_type", nullable = false)
    private TokenType type;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "expiration_date", nullable = false)
    private Instant expirationDate;

    Token() {
        // Just for Hibernate, we love you!
    }

    public Token(final Long userId, final String token, final TokenType type, final Instant expirationDate) {
        this.userId = userId;
        this.token = token;
        this.type = type;
        this.expirationDate = expirationDate;
    }

    public Long getTokenId() {
        return tokenId;
    }

    public Long getUserId() {
        return userId;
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

}