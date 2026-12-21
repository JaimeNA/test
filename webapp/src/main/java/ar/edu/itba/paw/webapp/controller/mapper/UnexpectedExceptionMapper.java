package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

/**
 * Whatever no other mapper answers is a bug of ours: it is logged, and the client gets a 500 in
 * the API's error format, without the exception's message. Jersey picks the mapper of the closest
 * type, so the domain exceptions, {@code AccessDeniedException} and {@code WebApplicationException}
 * keep their own answers.
 */
@Provider
public class UnexpectedExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOGGER = LoggerFactory.getLogger(UnexpectedExceptionMapper.class);
    private static final String CODE = "INTERNAL_ERROR";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final Throwable exception) {
        LOGGER.error("Unexpected error answering a request", exception);
        return Problems.response(Response.Status.INTERNAL_SERVER_ERROR, CODE,
                Problems.message(messages, headers, "api.error.internal"));
    }
}
