package ar.edu.itba.paw.webapp.controller;

import java.util.List;
import java.util.stream.Collectors;

import javax.ws.rs.GET;
import javax.ws.rs.NotFoundException;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.services.NeighborhoodService;
import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ApiPaths;
import ar.edu.itba.paw.webapp.representation.NeighborhoodRepresentation;

/**
 * The catalog of neighborhoods where in-person classes take place. It is bounded by design, so
 * it is not paginated, and it only changes with a deploy: public, cached for a day.
 */
@Path(ApiPaths.NEIGHBORHOODS)
@Component
public class NeighborhoodController {

    private final NeighborhoodService neighborhoodService;

    @Autowired
    public NeighborhoodController(final NeighborhoodService neighborhoodService) {
        this.neighborhoodService = neighborhoodService;
    }

    /** Every neighborhood, ordered by name. */
    @GET
    @Produces(ApiMediaTypes.NEIGHBORHOOD)
    public Response list(@Context final UriInfo uriInfo) {
        final List<NeighborhoodRepresentation> neighborhoods = neighborhoodService.listAll().stream()
                .map(neighborhood -> NeighborhoodRepresentation.of(uriInfo, neighborhood))
                .collect(Collectors.toList());
        return Catalogs.cached(Response.ok(new GenericEntity<List<NeighborhoodRepresentation>>(neighborhoods) { }));
    }

    /** One neighborhood, where a tutor's {@code neighborhood.self} link points. */
    @GET
    @Path("{id:\\d+}")
    @Produces(ApiMediaTypes.NEIGHBORHOOD)
    public Response getById(@PathParam("id") final long id, @Context final UriInfo uriInfo) {
        return Catalogs.cached(Response.ok(NeighborhoodRepresentation.of(uriInfo,
                neighborhoodService.findById(id).orElseThrow(NotFoundException::new))));
    }
}
