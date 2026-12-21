package ar.edu.itba.paw.webapp.controller;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import org.springframework.stereotype.Component;

import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.RootRepresentation;

/**
 * The API root, public. It is also where the SPA signs in: the Basic credentials go in a request
 * to it, and its response carries the tokens. That is why it sets no Cache-Control of its own and
 * keeps Spring Security's {@code no-store}: no cache may keep a response with someone's tokens.
 */
@Path("/")
@Component
public class RootController {

    @GET
    @Produces(ApiMediaTypes.ROOT)
    public Response get(@Context final UriInfo uriInfo) {
        return Response.ok(RootRepresentation.of(uriInfo)).build();
    }
}
