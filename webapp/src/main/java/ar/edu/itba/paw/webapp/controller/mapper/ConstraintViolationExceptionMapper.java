package ar.edu.itba.paw.webapp.controller.mapper;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import javax.validation.ElementKind;
import javax.validation.Path;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

import ar.edu.itba.paw.webapp.representation.ProblemRepresentation.FieldErrorRepresentation;

/**
 * Bean Validation rejected the request (a query parameter or a body field):
 * 400, with each invalid field and its message so the SPA shows it next to
 * the input. A violation on what a resource returns is a bug of ours, not the
 * client's: it stays a 500.
 */
// TODO(i18n): the violation messages are interpolated in the server's locale, not the request's.
@Provider
public class ConstraintViolationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    private static final String CODE = "INVALID_INPUT";

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final ConstraintViolationException exception) {
        if (exception.getConstraintViolations().stream().anyMatch(ConstraintViolationExceptionMapper::isOnResponse)) {
            return Response.serverError().build();
        }
        final List<FieldErrorRepresentation> errors = exception.getConstraintViolations().stream()
                .map(violation -> new FieldErrorRepresentation(field(violation), violation.getMessage()))
                .collect(Collectors.toList());
        return Problems.response(Response.Status.BAD_REQUEST, CODE,
                Problems.message(messages, headers, "api.error.invalidInput"), errors);
    }

    private static boolean isOnResponse(final ConstraintViolation<?> violation) {
        return StreamSupport.stream(violation.getPropertyPath().spliterator(), false)
                .anyMatch(node -> node.getKind() == ElementKind.RETURN_VALUE);
    }

    /** The last node of the path: the form field, which is named as its parameter. */
    private static String field(final ConstraintViolation<?> violation) {
        String last = null;
        for (final Path.Node node : violation.getPropertyPath()) {
            last = node.getName();
        }
        return last;
    }
}
