package ar.edu.itba.paw.webapp.controller;

import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.auth.CurrentUser;
import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ApiPaths;
import ar.edu.itba.paw.webapp.representation.FavoriteRepresentation;

/**
 * A student's favorite tutors, one resource per pair: {@code /favorites/{studentId},{tutorId}}.
 * Only the student themself may read or change their own.
 */
@Path(ApiPaths.FAVORITES)
@Component
public class FavoriteController {

    private static final String PAIR = "{studentId:\\d+},{tutorId:\\d+}";

    private final TutorService tutorService;
    private final CurrentUser currentUser;

    @Autowired
    public FavoriteController(final TutorService tutorService, final CurrentUser currentUser) {
        this.tutorService = tutorService;
        this.currentUser = currentUser;
    }

    /** 200 if the student marked the tutor, 404 if not. */
    @GET
    @Path(PAIR)
    @Produces(ApiMediaTypes.FAVORITE)
    @PreAuthorize("hasPermission(#studentId, 'user', 'self')")
    public Response get(@PathParam("studentId") final long studentId, @PathParam("tutorId") final long tutorId,
                        @Context final UriInfo uriInfo) {
        tutorService.getFavorite(student(), tutorId);
        return Response.ok(FavoriteRepresentation.of(uriInfo, studentId, tutorId)).build();
    }

    /** Marks the tutor: 201 the first time, 204 when it already was a favorite. */
    @PUT
    @Path(PAIR)
    @Produces(ApiMediaTypes.FAVORITE)
    @PreAuthorize("hasPermission(#studentId, 'user', 'self')")
    public Response put(@PathParam("studentId") final long studentId, @PathParam("tutorId") final long tutorId,
                        @Context final UriInfo uriInfo) {
        if (!tutorService.addFavorite(student(), tutorId)) {
            return Response.noContent().build();
        }
        return Response.created(FavoriteRepresentation.self(uriInfo, studentId, tutorId))
                .entity(FavoriteRepresentation.of(uriInfo, studentId, tutorId)).build();
    }

    /** Unmarks the tutor; idempotent. */
    @DELETE
    @Path(PAIR)
    @PreAuthorize("hasPermission(#studentId, 'user', 'self')")
    public Response delete(@PathParam("studentId") final long studentId, @PathParam("tutorId") final long tutorId) {
        tutorService.removeFavorite(student(), tutorId);
        return Response.noContent().build();
    }

    /** The rule of every method makes the caller the student of the path. */
    private User student() {
        return currentUser.get().orElseThrow(IllegalStateException::new);
    }
}
