package ar.edu.itba.paw.persistence;

import java.util.List;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Neighborhood;

/**
 * Sole reader of the {@code neighborhoods} catalog. The table is seeded by
 * {@code schema.sql} and has no writer.
 */
@Repository
public class NeighborhoodJpaDao implements NeighborhoodDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<Neighborhood> findAll() {
        return em.createQuery("FROM Neighborhood n ORDER BY n.name", Neighborhood.class)
                .getResultList();
    }

    @Override
    public Optional<Neighborhood> findById(final long id) {
        return Optional.ofNullable(em.find(Neighborhood.class, id));
    }
}
