package ar.edu.itba.paw.webapp.representation;

import java.net.URI;

import javax.ws.rs.core.UriInfo;

import ar.edu.itba.paw.model.Neighborhood;

/** A neighborhood of the catalog. Its name is a proper noun: it is not translated. */
public class NeighborhoodRepresentation {

    private long id;
    private String name;
    private URI self;

    public NeighborhoodRepresentation() {
        // For MOXy.
    }

    public static NeighborhoodRepresentation of(final UriInfo uriInfo, final Neighborhood neighborhood) {
        final NeighborhoodRepresentation representation = new NeighborhoodRepresentation();
        representation.id = neighborhood.getId();
        representation.name = neighborhood.getName();
        representation.self = uriInfo.getBaseUriBuilder()
                .path(ApiPaths.NEIGHBORHOODS)
                .path(String.valueOf(neighborhood.getId()))
                .build();
        return representation;
    }

    public long getId() { return id; }
    public void setId(final long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(final String name) { this.name = name; }

    public URI getSelf() { return self; }
    public void setSelf(final URI self) { this.self = self; }
}
