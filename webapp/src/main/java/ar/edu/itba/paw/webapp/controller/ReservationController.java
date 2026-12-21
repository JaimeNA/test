package ar.edu.itba.paw.webapp.controller;

import java.util.List;
import java.util.stream.Collectors;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.ws.rs.BeanParam;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.CacheControl;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.EntityTag;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Request;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.webapp.auth.CurrentUser;
import ar.edu.itba.paw.webapp.form.ReservationForm;
import ar.edu.itba.paw.webapp.form.ReservationSearchForm;
import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ApiPaths;
import ar.edu.itba.paw.webapp.representation.ReservationRepresentation;

@Path(ApiPaths.RESERVATIONS)
@Component
public class ReservationController {

    private final ReservationService reservationService;
    private final CurrentUser currentUser;

    @Autowired
    public ReservationController(final ReservationService reservationService, final CurrentUser currentUser) {
        this.reservationService = reservationService;
        this.currentUser = currentUser;
    }

    /** A request for a class: the caller is the student, and the tutor confirms it later. */
    @POST
    @Consumes(ApiMediaTypes.RESERVATION)
    @Produces(ApiMediaTypes.RESERVATION)
    public Response create(@Valid @NotNull final ReservationForm form, @Context final UriInfo uriInfo) {
        // The security rule for this verb requires a signed-in student.
        final Reservation reservation = reservationService.createReservation(form.tutorId(),
                currentUser.get().orElseThrow(IllegalStateException::new), form.getLanguage(),
                form.startInstant(), form.endInstant());
        return Response.created(ReservationRepresentation.self(uriInfo, reservation))
                .entity(ReservationRepresentation.of(uriInfo, reservation)).build();
    }

    /**
     * A user's classes, as student ({@code ?student=}) or as tutor ({@code ?tutor=}), newest first,
     * optionally those starting in {@code [from, to)} (a month of the calendar). Only one's own; an
     * admin may list anyone's, or every class without filters.
     */
    @GET
    @Produces(ApiMediaTypes.RESERVATION)
    @PreAuthorize("hasRole('ADMIN') or ((#form.student != null or #form.tutor != null)"
            + " and (#form.student == null or hasPermission(#form.student, 'user', 'self'))"
            + " and (#form.tutor == null or hasPermission(#form.tutor, 'user', 'self')))")
    public Response search(@Valid @BeanParam final ReservationSearchForm form, @Context final UriInfo uriInfo) {
        final PageDTO<Reservation> page =
                reservationService.search(form.toCriteria(), form.getPage(), form.getPageSize());
        final List<ReservationRepresentation> reservations = page.getItems().stream()
                .map(reservation -> ReservationRepresentation.of(uriInfo, reservation))
                .collect(Collectors.toList());
        return Pagination.ok(uriInfo, page,
                new GenericEntity<List<ReservationRepresentation>>(reservations) { }).build();
    }

    /** A class, visible only to its student and its tutor. */
    @GET
    @Path("{id}")
    @Produces(ApiMediaTypes.RESERVATION)
    @PreAuthorize("hasPermission(#id, 'reservation', 'participant')")
    public Response getById(@PathParam("id") final long id, @Context final UriInfo uriInfo,
                            @Context final Request request) {
        final ReservationRepresentation representation =
                ReservationRepresentation.of(uriInfo, reservationService.getById(id));
        final EntityTag tag = representation.entityTag();
        final Response.ResponseBuilder notModified = request.evaluatePreconditions(tag);
        return cacheable(notModified != null ? notModified : Response.ok(representation), tag).build();
    }

    /** Private (it depends on who asks) and always revalidated: the state changes under the same URI. */
    private static Response.ResponseBuilder cacheable(final Response.ResponseBuilder builder, final EntityTag tag) {
        final CacheControl cacheControl = new CacheControl();
        cacheControl.setPrivate(true);
        cacheControl.setNoCache(true);
        return builder.cacheControl(cacheControl).tag(tag)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT + ", " + HttpHeaders.ACCEPT_LANGUAGE);
    }
}
