package ar.edu.itba.paw.services;

import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.Neighborhood;

/** Read-only access to the catalog of CABA neighborhoods. */
public interface NeighborhoodService {

    /** Every neighborhood, ordered by name, for the pickers in the UI. */
    List<Neighborhood> listAll();

    /** The neighborhood with that id, if it exists in the catalog. */
    Optional<Neighborhood> findById(long id);
}
