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

import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.services.RecurringReservationService;
import ar.edu.itba.paw.webapp.auth.CurrentUser;
import ar.edu.itba.paw.webapp.form.RecurringReservationSearchForm;
import ar.edu.itba.paw.webapp.form.ReservationForm;
import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ApiPaths;
import ar.edu.itba.paw.webapp.representation.RecurringReservationRepresentation;

@Path(ApiPaths.RECURRING_RESERVATIONS)
@Component
public class RecurringReservationController {

    private final RecurringReservationService recurringReservationService;
    private final CurrentUser currentUser;

    @Autowired
    public RecurringReservationController(final RecurringReservationService recurringReservationService,
                                          final CurrentUser currentUser) {
        this.recurringReservationService = recurringReservationService;
        this.currentUser = currentUser;
    }

    /**
     * A request for a weekly class, with the span of its first class: the caller is the student, and
     * the tutor confirms it later. The body is the one of a single class.
     */
    @POST
    @Consumes(ApiMediaTypes.RECURRING_RESERVATION)
    @Produces(ApiMediaTypes.RECURRING_RESERVATION)
    public Response create(@Valid @NotNull final ReservationForm form, @Context final UriInfo uriInfo) {
        // The security rule for this verb requires a signed-in student.
        final RecurringReservation series = recurringReservationService.bookRecurringClass(form.tutorId(),
                currentUser.get().orElseThrow(IllegalStateException::new), form.getLanguage(),
                form.startInstant(), form.endInstant());
        return Response.created(RecurringReservationRepresentation.self(uriInfo, series))
                .entity(RecurringReservationRepresentation.of(uriInfo, series)).build();
    }

    /**
     * A user's weekly classes, as student ({@code ?student=}) or as tutor ({@code ?tutor=}), the
     * latest first class first. Only one's own; an admin may list anyone's, or every one without filters.
     */
    @GET
    @Produces(ApiMediaTypes.RECURRING_RESERVATION)
    @PreAuthorize("hasRole('ADMIN') or ((#form.student != null or #form.tutor != null)"
            + " and (#form.student == null or hasPermission(#form.student, 'user', 'self'))"
            + " and (#form.tutor == null or hasPermission(#form.tutor, 'user', 'self')))")
    public Response search(@Valid @BeanParam final RecurringReservationSearchForm form,
                           @Context final UriInfo uriInfo) {
        final PageDTO<RecurringReservation> page =
                recurringReservationService.search(form.toCriteria(), form.getPage(), form.getPageSize());
        final List<RecurringReservationRepresentation> series = page.getItems().stream()
                .map(item -> RecurringReservationRepresentation.of(uriInfo, item))
                .collect(Collectors.toList());
        return Pagination.ok(uriInfo, page,
                new GenericEntity<List<RecurringReservationRepresentation>>(series) { }).build();
    }

    /** A weekly class, visible only to its student and its tutor. */
    @GET
    @Path("{id}")
    @Produces(ApiMediaTypes.RECURRING_RESERVATION)
    @PreAuthorize("hasPermission(#id, 'recurringReservation', 'participant')")
    public Response getById(@PathParam("id") final long id, @Context final UriInfo uriInfo,
                            @Context final Request request) {
        final RecurringReservationRepresentation representation =
                RecurringReservationRepresentation.of(uriInfo, recurringReservationService.getById(id));
        final EntityTag tag = representation.entityTag();
        final Response.ResponseBuilder notModified = request.evaluatePreconditions(tag);
        final CacheControl cacheControl = new CacheControl();
        // Private (it depends on who asks) and always revalidated: the state changes under the same URI.
        cacheControl.setPrivate(true);
        cacheControl.setNoCache(true);
        return (notModified != null ? notModified : Response.ok(representation))
                .cacheControl(cacheControl).tag(tag)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT + ", " + HttpHeaders.ACCEPT_LANGUAGE).build();
    }
}
