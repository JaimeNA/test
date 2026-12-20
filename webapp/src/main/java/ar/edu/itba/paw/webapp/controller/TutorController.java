package ar.edu.itba.paw.webapp.controller;

import java.util.List;
import java.util.stream.Collectors;

import javax.validation.Valid;
import javax.ws.rs.BeanParam;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.services.ReviewService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.form.TutorSearchForm;
import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ApiPaths;
import ar.edu.itba.paw.webapp.representation.TutorRepresentation;
import ar.edu.itba.paw.webapp.representation.TutorSummaryRepresentation;

// TODO(cache): ETag + Vary (Accept, Accept-Language) once the API agrees how a tutor's version is computed.
@Path(ApiPaths.TUTORS)
@Component
public class TutorController {

    private final TutorService tutorService;
    private final ReviewService reviewService;

    @Autowired
    public TutorController(final TutorService tutorService, final ReviewService reviewService) {
        this.tutorService = tutorService;
        this.reviewService = reviewService;
    }

    /**
     * The search: filters, favorites, suggestions and, sorted by affinity, the
     * search assistant. A page past the last one is an empty list.
     */
    // TODO(auth): favoritedBy and suggestedFor are a user's own lists: only that user may ask for them,
    // with @PreAuthorize once the JWT principal exists.
    @GET
    @Produces(ApiMediaTypes.TUTOR_SUMMARY)
    public Response search(@Valid @BeanParam final TutorSearchForm form, @Context final UriInfo uriInfo) {
        final PageDTO<TutorMatchDTO> page = tutorService.search(form.toCriteria());
        final List<TutorSummaryRepresentation> tutors = page.getItems().stream()
                .map(match -> TutorSummaryRepresentation.of(uriInfo, match))
                .collect(Collectors.toList());
        return Pagination.ok(uriInfo, page, new GenericEntity<List<TutorSummaryRepresentation>>(tutors) { })
                .build();
    }

    // TODO(auth): pass the authenticated user (null is a visitor) so the tutor and the admins see a paused profile.
    @GET
    @Path("{id}")
    @Produces(ApiMediaTypes.TUTOR)
    public Response getById(@PathParam("id") final long id, @Context final UriInfo uriInfo) {
        final Tutor tutor = tutorService.getVisibleById(id, null);
        return Response.ok(TutorRepresentation.of(uriInfo, tutor,
                tutorService.getCurrentAvailability(id), reviewService.getSummary(id))).build();
    }

    // TODO(tutors): soft delete with its rules (see the tutors REST plan); admin only (WebAuthConfig).
    @DELETE
    @Path("{id}")
    public Response deleteById(@PathParam("id") final long id) {
        tutorService.delete(id);
        return Response.noContent().build();
    }
}
