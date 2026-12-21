package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.exceptions.TutorLanguageNotFoundException;

/** The tutor stopped offering that language: 404. */
@Provider
public class TutorLanguageNotFoundExceptionMapper implements ExceptionMapper<TutorLanguageNotFoundException> {

    private static final String CODE = "TUTOR_LANGUAGE_NOT_FOUND";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final TutorLanguageNotFoundException exception) {
        return Problems.response(Response.Status.NOT_FOUND, CODE,
                Problems.message(messages, headers, "api.error.tutorLanguageNotFound"));
    }
}
