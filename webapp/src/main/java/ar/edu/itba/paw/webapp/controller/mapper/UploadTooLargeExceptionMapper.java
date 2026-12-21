package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.webapp.form.validation.UploadedFile;
import ar.edu.itba.paw.webapp.providers.UploadTooLargeException;

/** An upload cut before reading it: 413 if too big, 411 if it did not declare its size. */
@Provider
public class UploadTooLargeExceptionMapper implements ExceptionMapper<UploadTooLargeException> {

    private static final long BYTES_PER_MB = 1024L * 1024;

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final UploadTooLargeException exception) {
        if (exception.isLengthMissing()) {
            return Problems.response(Response.Status.LENGTH_REQUIRED, "UPLOAD_LENGTH_REQUIRED",
                    Problems.message(messages, headers, "api.error.uploadLengthRequired"));
        }
        return Problems.response(Response.Status.REQUEST_ENTITY_TOO_LARGE, "UPLOAD_TOO_LARGE",
                Problems.message(messages, headers, "api.error.uploadTooLarge",
                        UploadedFile.MAX_BYTES / BYTES_PER_MB));
    }
}
