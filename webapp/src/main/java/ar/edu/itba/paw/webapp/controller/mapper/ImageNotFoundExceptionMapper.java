package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.exceptions.ImageNotFoundException;

/** No image with that id: 404, never a placeholder (the fallback avatar is the SPA's call). */
@Provider
public class ImageNotFoundExceptionMapper implements ExceptionMapper<ImageNotFoundException> {

    private static final String CODE = "IMAGE_NOT_FOUND";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final ImageNotFoundException exception) {
        return Problems.response(Response.Status.NOT_FOUND, CODE,
                Problems.message(messages, headers, "api.error.imageNotFound"));
    }
}
