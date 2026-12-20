package ar.edu.itba.paw.webapp.controller;

import java.util.List;
import java.util.stream.Collectors;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.ws.rs.Consumes;
import javax.ws.rs.BeanParam;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.PATCH;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.SavedDTO;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.ReviewService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.auth.CurrentUser;
import ar.edu.itba.paw.webapp.auth.JwtTokenUtil;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;
import ar.edu.itba.paw.webapp.form.SlotRangeForm;
import ar.edu.itba.paw.webapp.form.TutorForm;
import ar.edu.itba.paw.webapp.form.TutorPatchForm;
import ar.edu.itba.paw.webapp.form.TutorSearchForm;
import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ApiPaths;
import ar.edu.itba.paw.webapp.representation.SlotRepresentation;
import ar.edu.itba.paw.webapp.representation.TutorRepresentation;
import ar.edu.itba.paw.webapp.representation.TutorSummaryRepresentation;

// TODO(cache): ETag + Vary (Accept, Accept-Language) once the API agrees how a tutor's version is computed.
@Path(ApiPaths.TUTORS)
@Component
public class TutorController {

    private final TutorService tutorService;
    private final ReviewService reviewService;
    private final ReservationService reservationService;
    private final CurrentUser currentUser;
    private final JwtTokenUtil jwtTokenUtil;

    @Autowired
    public TutorController(final TutorService tutorService, final ReviewService reviewService,
                           final ReservationService reservationService, final CurrentUser currentUser,
                           final JwtTokenUtil jwtTokenUtil) {
        this.tutorService = tutorService;
        this.reviewService = reviewService;
        this.reservationService = reservationService;
        this.currentUser = currentUser;
        this.jwtTokenUtil = jwtTokenUtil;
    }

    /**
     * The search: filters, favorites, suggestions and, sorted by affinity, the
     * search assistant. A page past the last one is an empty list.
     */
    @GET
    @Produces(ApiMediaTypes.TUTOR_SUMMARY)
    @PreAuthorize("(#form.favoritedBy == null or hasPermission(#form.favoritedBy, 'user', 'self'))"
            + " and (#form.suggestedFor == null or hasPermission(#form.suggestedFor, 'user', 'self'))")
    public Response search(@Valid @BeanParam final TutorSearchForm form, @Context final UriInfo uriInfo) {
        final PageDTO<TutorMatchDTO> page = tutorService.search(form.toCriteria());
        final List<TutorSummaryRepresentation> tutors = page.getItems().stream()
                .map(match -> TutorSummaryRepresentation.of(uriInfo, match))
                .collect(Collectors.toList());
        return Pagination.ok(uriInfo, page, new GenericEntity<List<TutorSummaryRepresentation>>(tutors) { })
                .build();
    }

    /** A paused profile is visible only to its tutor and to the admins. */
    @GET
    @Path("{id}")
    @Produces(ApiMediaTypes.TUTOR)
    public Response getById(@PathParam("id") final long id, @Context final UriInfo uriInfo) {
        final Tutor tutor = tutorService.getVisibleById(id, currentUser.get().orElse(null));
        return Response.ok(representationOf(tutor, uriInfo)).build();
    }

    /**
     * The blocks of the tutor's agenda in a range of at most a week, free or taken; without a range,
     * the first week a student can book. Visible to whoever can see the profile.
     */
    @GET
    @Path("{id}/" + ApiPaths.SLOTS)
    @Produces(ApiMediaTypes.SLOT)
    public Response getSlots(@PathParam("id") final long id, @Valid @BeanParam final SlotRangeForm range) {
        final Tutor tutor = tutorService.getVisibleById(id, currentUser.get().orElse(null));
        final List<SlotRepresentation> slots = reservationService.getSlots(tutor, range.getFrom(), range.getTo())
                .stream()
                .map(SlotRepresentation::of)
                .collect(Collectors.toList());
        return Response.ok(new GenericEntity<List<SlotRepresentation>>(slots) { }).build();
    }

    /**
     * Creates the user's own profile as a draft (201, with a new token pair:
     * the user is a tutor from now on) or replaces it (200). The photo and
     * the certificates are uploaded apart.
     */
    @PUT
    @Path("{id}")
    @Consumes(ApiMediaTypes.TUTOR)
    @Produces(ApiMediaTypes.TUTOR)
    @PreAuthorize("hasPermission(#id, 'tutorProfile', 'owner')")
    public Response save(@PathParam("id") final long id, @Valid @NotNull final TutorForm form,
                         @Context final UriInfo uriInfo, @Context final HttpServletResponse response) {
        final SavedDTO<Tutor> saved = tutorService.save(id, form.toPublication());
        final TutorRepresentation body = representationOf(tutorService.getById(id), uriInfo);
        if (!saved.isCreated()) {
            return Response.ok(body).build();
        }
        jwtTokenUtil.issueTokens(response, new PawUserDetails(saved.getValue().getUser()));
        return Response.created(uriInfo.getAbsolutePath()).entity(body).build();
    }

    /** Publishes the user's own profile or pauses it. */
    @PATCH
    @Path("{id}")
    @Consumes(ApiMediaTypes.MERGE_PATCH)
    @Produces(ApiMediaTypes.TUTOR)
    @PreAuthorize("hasPermission(#id, 'tutorProfile', 'owner')")
    public Response patch(@PathParam("id") final long id, @Valid @NotNull final TutorPatchForm form,
                          @Context final UriInfo uriInfo) {
        if (form.getPublished()) {
            tutorService.resumePublication(id);
        } else {
            tutorService.pausePublication(id);
        }
        return Response.ok(representationOf(tutorService.getById(id), uriInfo)).build();
    }

    private TutorRepresentation representationOf(final Tutor tutor, final UriInfo uriInfo) {
        return TutorRepresentation.of(uriInfo, tutor,
                tutorService.getCurrentAvailability(tutor.getId()), reviewService.getSummary(tutor.getId()));
    }

    // TODO(tutors): soft delete with its rules (see the tutors REST plan); admin only (WebAuthConfig).
    @DELETE
    @Path("{id}")
    public Response deleteById(@PathParam("id") final long id) {
        tutorService.delete(id);
        return Response.noContent().build();
    }
}
