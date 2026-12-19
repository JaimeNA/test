package ar.edu.itba.paw.webapp.controller.mapper;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;

import org.springframework.context.MessageSource;

import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ProblemRepresentation;
import ar.edu.itba.paw.webapp.representation.ProblemRepresentation.FieldErrorRepresentation;

/** Builds the error responses of the mappers, with their title translated to the request's language. */
final class Problems {

    private Problems() {
    }

    static Response response(final Response.Status status, final String code, final String title) {
        return response(status, code, title, Collections.emptyList());
    }

    static Response response(final Response.Status status, final String code, final String title,
            final List<FieldErrorRepresentation> errors) {
        return Response.status(status)
                .type(ApiMediaTypes.PROBLEM)
                .entity(ProblemRepresentation.of(status.getStatusCode(), code, title, errors))
                .build();
    }

    // TODO(i18n): the API resolves the language in one place (the profile's when signed in); use it here.
    static String message(final MessageSource messages, final HttpHeaders headers, final String key,
            final Object... args) {
        return messages.getMessage(key, args, locale(headers));
    }

    private static Locale locale(final HttpHeaders headers) {
        final List<Locale> accepted = headers.getAcceptableLanguages();
        return accepted.isEmpty() ? Locale.ROOT : accepted.get(0);
    }
}
