package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.exceptions.FavoriteAlreadyExistsException;

/** A concurrent request stored the same favorite first: 409, and repeating the request answers 204. */
@Provider
public class FavoriteAlreadyExistsExceptionMapper implements ExceptionMapper<FavoriteAlreadyExistsException> {

    private static final String CODE = "FAVORITE_ALREADY_EXISTS";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final FavoriteAlreadyExistsException exception) {
        return Problems.response(Response.Status.CONFLICT, CODE,
                Problems.message(messages, headers, "api.error.favoriteAlreadyExists"));
    }
}
