package ar.edu.itba.paw.webapp.controller.mapper;

import java.util.EnumSet;
import java.util.Set;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationRejection;
import ar.edu.itba.paw.model.exceptions.ReservationRejectedException;

/**
 * A booking the domain refuses: 409 when the request is valid but the current state forbids it
 * (the time is taken, too many pending), 400 when the request itself cannot be accepted.
 */
@Provider
public class ReservationRejectedExceptionMapper implements ExceptionMapper<ReservationRejectedException> {

    private static final Set<ReservationRejection> STATE_DEPENDENT =
            EnumSet.of(ReservationRejection.CONFLICT, ReservationRejection.TOO_MANY_PENDING_REQUESTS);

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final ReservationRejectedException exception) {
        final ReservationRejection rejection = exception.getRejection();
        final Response.Status status = STATE_DEPENDENT.contains(rejection)
                ? Response.Status.CONFLICT : Response.Status.BAD_REQUEST;
        // An argument makes the message go through MessageFormat, where a quote is an escape: pass one
        // only where the text has a placeholder.
        final Object[] args = rejection == ReservationRejection.MAX_DURATION_EXCEEDED
                ? new Object[] { Reservation.MAX_DURATION_HOURS } : new Object[0];
        return Problems.response(status, "RESERVATION_" + rejection.name(),
                Problems.message(messages, headers, "reservation.error." + rejection.name(), args));
    }
}
