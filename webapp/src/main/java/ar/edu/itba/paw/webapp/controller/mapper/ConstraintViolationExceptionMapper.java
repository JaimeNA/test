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

    /**
     * The field as the client wrote it, from the body or query it sent:
     * {@code pageSize}, {@code availability[0].day}. The method and its
     * parameter are Java names, so they are left out unless the parameter itself
     * is what is invalid.
     */
    private static String field(final ConstraintViolation<?> violation) {
        final StringBuilder field = new StringBuilder();
        String parameter = null;
        for (final Path.Node node : violation.getPropertyPath()) {
            if (node.getKind() == ElementKind.METHOD) {
                continue;
            }
            if (node.getKind() == ElementKind.PARAMETER) {
                parameter = node.getName();
                continue;
            }
            if (node.isInIterable()) {
                field.append('[').append(node.getIndex() != null ? node.getIndex() : node.getKey()).append(']');
            }
            if (node.getKind() != ElementKind.CONTAINER_ELEMENT && node.getName() != null) {
                field.append(field.length() == 0 ? "" : ".").append(node.getName());
            }
        }
        return field.length() == 0 ? parameter : field.toString();
    }
}
