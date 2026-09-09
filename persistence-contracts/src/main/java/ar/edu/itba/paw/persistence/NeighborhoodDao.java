package ar.edu.itba.paw.persistence;

import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.Neighborhood;

/**
 * Reads the neighborhood catalog. The {@code neighborhoods} table is seeded by
 * {@code schema.sql} and never written by the application, so this DAO is
 * read-only.
 */
public interface NeighborhoodDao {

    /** Every neighborhood, ordered by name. */
    List<Neighborhood> findAll();

    /** The neighborhood with that id, if it exists in the catalog. */
    Optional<Neighborhood> findById(long id);
}
