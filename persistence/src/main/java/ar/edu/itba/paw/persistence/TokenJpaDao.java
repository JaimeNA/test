package ar.edu.itba.paw.persistence;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;

import java.util.Optional;
import java.time.Instant;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;

@Repository
public class TokenJpaDao implements TokenDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Token createToken(final Long userId, final String token, final TokenType type, final Instant expirationDate) {
        final Token newToken = new Token(userId, token, type, expirationDate);

        em.createQuery("DELETE FROM Token WHERE userId = :userId AND type = :type")
            .setParameter("userId", userId)
            .setParameter("type", type)
            .executeUpdate();

        em.persist(newToken);
        return newToken;
    }

    @Override
    public void delete(final Long tokenId) { 
        em.createQuery("DELETE FROM Token WHERE tokenId = :tokenId")
            .setParameter("tokenId", tokenId)
            .executeUpdate();
    }

    @Override
    public Optional<Token> findByToken(final String token) {
        final TypedQuery<Token> query = em.createQuery(
            "FROM Token WHERE token = :token", Token.class
        );

        query.setParameter("token", token);
        return query.getResultList().stream().findFirst();
    }

}