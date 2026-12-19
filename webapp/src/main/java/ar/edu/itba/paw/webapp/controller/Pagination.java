package ar.edu.itba.paw.webapp.controller;

import java.net.URI;

import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import ar.edu.itba.paw.model.dto.PageDTO;

/**
 * A page of a collection travels in headers: the body is the list, {@code Link}
 * carries the pages ({@code first}, {@code prev}, {@code next}, {@code last})
 * and {@code X-Total-Count} the total. The links are the request's own URI with
 * another page, so they keep every active filter.
 */
final class Pagination {

    private static final String TOTAL_COUNT_HEADER = "X-Total-Count";
    private static final String PAGE_PARAM = "page";

    private Pagination() {
    }

    static Response.ResponseBuilder ok(final UriInfo uriInfo, final PageDTO<?> page, final Object entity) {
        final int last = Math.max(page.getTotalPages(), 1);
        final Response.ResponseBuilder response = Response.ok(entity)
                .header(TOTAL_COUNT_HEADER, page.getTotalItems())
                .link(pageUri(uriInfo, 1), "first")
                .link(pageUri(uriInfo, last), "last");
        if (page.getPage() > 1) {
            // A page past the last one points back to the last, which exists.
            response.link(pageUri(uriInfo, Math.min(page.getPage() - 1, last)), "prev");
        }
        if (page.getPage() < page.getTotalPages()) {
            response.link(pageUri(uriInfo, page.getPage() + 1), "next");
        }
        return response;
    }

    private static URI pageUri(final UriInfo uriInfo, final int page) {
        return uriInfo.getRequestUriBuilder().replaceQueryParam(PAGE_PARAM, page).build();
    }
}
