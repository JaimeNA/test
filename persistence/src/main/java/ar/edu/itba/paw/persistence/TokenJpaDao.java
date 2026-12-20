package ar.edu.itba.paw.persistence;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;

import java.util.Optional;
import java.time.Instant;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Token;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.model.User;

@Repository
public class TokenJpaDao implements TokenDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Token createToken(final User user, final String token, final TokenType type, final Instant expirationDate) {
        final Token newToken = new Token(user, token, type, expirationDate);

        em.createQuery("DELETE FROM Token t WHERE t.user = :user AND t.type = :type")
            .setParameter("user", user)
            .setParameter("type", type)
            .executeUpdate();

        em.persist(newToken);
        return newToken;
    }

    @Override
    public void delete(final long tokenId) {
        em.createQuery("DELETE FROM Token t WHERE t.tokenId = :tokenId")
            .setParameter("tokenId", tokenId)
            .executeUpdate();
    }

    @Override
    public Optional<Token> findByToken(final String token) {
        final TypedQuery<Token> query = em.createQuery(
            "SELECT t FROM Token t JOIN FETCH t.user WHERE t.token = :token", Token.class
        );

        query.setParameter("token", token);
        return query.getResultList().stream().findFirst();
    }

}