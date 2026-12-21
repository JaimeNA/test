package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.exceptions.CertificateChangedException;

/** The certificate was replaced or removed while it was being reviewed: 409. */
@Provider
public class CertificateChangedExceptionMapper implements ExceptionMapper<CertificateChangedException> {

    private static final String CODE = "CERTIFICATE_CHANGED";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final CertificateChangedException exception) {
        return Problems.response(Response.Status.CONFLICT, CODE,
                Problems.message(messages, headers, "api.error.certificateChanged"));
    }
}
