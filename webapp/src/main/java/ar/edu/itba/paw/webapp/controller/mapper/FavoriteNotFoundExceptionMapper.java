package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.exceptions.FavoriteNotFoundException;

/** The student did not mark that tutor as favorite: 404. */
@Provider
public class FavoriteNotFoundExceptionMapper implements ExceptionMapper<FavoriteNotFoundException> {

    private static final String CODE = "FAVORITE_NOT_FOUND";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final FavoriteNotFoundException exception) {
        return Problems.response(Response.Status.NOT_FOUND, CODE,
                Problems.message(messages, headers, "api.error.favoriteNotFound"));
    }
}
