package ar.edu.itba.paw.model.exceptions;

/** There is no neighborhood in the catalog with the given id. */
public class NeighborhoodNotFoundException extends RuntimeException {

    private final long neighborhoodId;

    public NeighborhoodNotFoundException(final long neighborhoodId) {
        super("There is no neighborhood with id " + neighborhoodId);
        this.neighborhoodId = neighborhoodId;
    }

    public long getNeighborhoodId() {
        return neighborhoodId;
    }
}
