package ar.edu.itba.paw.webapp.controller.mapper;

import java.util.EnumMap;
import java.util.Map;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;

/**
 * An error JAX-RS raised by itself: a body it could not read, a verb or media type the resource
 * does not take, a path no resource serves. Its status stays, and so does its {@code Allow};
 * the body becomes the API's error, so it never reaches the container as an HTML error page.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    private static final String DEFAULT_KEY = "api.error.requestFailed";
    private static final Map<Response.Status, String> KEYS = new EnumMap<>(Response.Status.class);

    static {
        KEYS.put(Response.Status.BAD_REQUEST, "api.error.malformedRequest");
        KEYS.put(Response.Status.NOT_FOUND, "api.error.notFound");
        KEYS.put(Response.Status.METHOD_NOT_ALLOWED, "api.error.methodNotAllowed");
        KEYS.put(Response.Status.NOT_ACCEPTABLE, "api.error.notAcceptable");
        KEYS.put(Response.Status.UNSUPPORTED_MEDIA_TYPE, "api.error.unsupportedMediaType");
    }

    @Autowired
    private MessageSource messages;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final WebApplicationException exception) {
        final Response original = exception.getResponse();
        final Response.Status status = Response.Status.fromStatusCode(original.getStatus());
        if (status == null || original.hasEntity()) {
            return original;
        }
        final Response problem = Problems.response(status, status.name(),
                Problems.message(messages, headers, KEYS.getOrDefault(status, DEFAULT_KEY)));
        if (original.getAllowedMethods().isEmpty()) {
            return problem;
        }
        return Response.fromResponse(problem).allow(original.getAllowedMethods()).build();
    }
}
