package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.exceptions.SelfFavoriteException;

/** A tutor cannot be their own favorite: the request itself is invalid (400). */
@Provider
public class SelfFavoriteExceptionMapper implements ExceptionMapper<SelfFavoriteException> {

    private static final String CODE = "SELF_FAVORITE";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final SelfFavoriteException exception) {
        return Problems.response(Response.Status.BAD_REQUEST, CODE,
                Problems.message(messages, headers, "api.error.selfFavorite"));
    }
}
