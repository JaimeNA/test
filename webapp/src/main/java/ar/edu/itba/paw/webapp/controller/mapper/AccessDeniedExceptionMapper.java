package ar.edu.itba.paw.webapp.controller.mapper;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.security.access.AccessDeniedException;

import ar.edu.itba.paw.webapp.auth.CurrentUser;

/**
 * An ownership rule ({@code @PreAuthorize} on a resource) said no. It runs
 * inside Jersey, which answers an exception it cannot map with a 500 before
 * Spring Security sees it, so the answer is given here: 401 to a visitor
 * (signing in may grant it), 403 to a signed-in user.
 */
@Provider
public class AccessDeniedExceptionMapper implements ExceptionMapper<AccessDeniedException> {

    private static final String UNAUTHORIZED = "UNAUTHORIZED";
    private static final String FORBIDDEN = "FORBIDDEN";

    @Autowired
    private MessageSource messages;

    @Autowired
    private CurrentUser currentUser;

    @Context
    private HttpHeaders headers;

    @Override
    public Response toResponse(final AccessDeniedException exception) {
        if (!currentUser.id().isPresent()) {
            return Problems.response(Response.Status.UNAUTHORIZED, UNAUTHORIZED,
                    Problems.message(messages, headers, "api.error.unauthorized"));
        }
        return Problems.response(Response.Status.FORBIDDEN, FORBIDDEN,
                Problems.message(messages, headers, "api.error.forbidden"));
    }
}
