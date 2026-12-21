package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.model.exceptions.CertificateLanguageNotOfferedException;

/** A certificate for a language the tutor does not offer: 409, it has to be offered first. */
@Provider
public class CertificateLanguageNotOfferedExceptionMapper implements ExceptionMapper<CertificateLanguageNotOfferedException> {

    private static final String CODE = "CERTIFICATE_LANGUAGE_NOT_OFFERED";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final CertificateLanguageNotOfferedException exception) {
        return Problems.response(Response.Status.CONFLICT, CODE,
                Problems.message(messages, headers, "api.error.certificateLanguageNotOffered"));
    }
}
