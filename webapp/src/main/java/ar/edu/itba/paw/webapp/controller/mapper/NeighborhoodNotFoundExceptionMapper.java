package ar.edu.itba.paw.webapp.controller.mapper;

import java.util.Collections;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException;
import ar.edu.itba.paw.webapp.representation.ProblemRepresentation.FieldErrorRepresentation;

/**
 * A tutor profile named a neighborhood the catalog does not have: the request
 * is invalid (400), and the error goes next to the field that carried it.
 */
@Provider
public class NeighborhoodNotFoundExceptionMapper implements ExceptionMapper<NeighborhoodNotFoundException> {

    private static final String CODE = "INVALID_INPUT";
    private static final String FIELD = "neighborhoodId";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final NeighborhoodNotFoundException exception) {
        return Problems.response(Response.Status.BAD_REQUEST, CODE,
                Problems.message(messages, headers, "api.error.invalidInput"),
                Collections.singletonList(new FieldErrorRepresentation(FIELD,
                        Problems.message(messages, headers, "api.error.neighborhoodNotFound"))));
    }
}
