package ar.edu.itba.paw.webapp.controller;

import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;

/** How every catalog is cached: the same for anyone, and it only changes with a deploy. */
final class Catalogs {

    private static final String CACHE_ONE_DAY = "public, max-age=86400";

    private Catalogs() {
    }

    static Response cached(final Response.ResponseBuilder response) {
        return response.header(HttpHeaders.CACHE_CONTROL, CACHE_ONE_DAY).build();
    }
}
