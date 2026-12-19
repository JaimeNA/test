package ar.edu.itba.paw.webapp.controller.mapper;

import java.util.Collections;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.glassfish.jersey.server.ParamException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.webapp.representation.ProblemRepresentation.FieldErrorRepresentation;

/**
 * A parameter JAX-RS could not convert. Jersey answers 404 for it, as if the
 * resource did not exist; a query parameter that is not valid (an unknown
 * language, a page that is not a number) is the client's input: 400. A path
 * parameter that is not an id names no resource, so it stays 404.
 */
@Provider
public class ParamExceptionMapper implements ExceptionMapper<ParamException> {

    private static final String INVALID_CODE = "INVALID_PARAMETER";
    private static final String NOT_FOUND_CODE = "NOT_FOUND";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final ParamException exception) {
        if (exception instanceof ParamException.PathParamException) {
            return Problems.response(Response.Status.NOT_FOUND, NOT_FOUND_CODE,
                    Problems.message(messages, headers, "api.error.notFound"));
        }
        final String parameter = exception.getParameterName();
        final String invalid = Problems.message(messages, headers, "api.error.invalidParameter", parameter);
        return Problems.response(Response.Status.BAD_REQUEST, INVALID_CODE,
                Problems.message(messages, headers, "api.error.invalidInput"),
                Collections.singletonList(new FieldErrorRepresentation(parameter, invalid)));
    }
}
