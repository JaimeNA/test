package ar.edu.itba.paw.webapp.representation;

import java.net.URI;

import javax.ws.rs.core.UriBuilder;
import javax.ws.rs.core.UriInfo;

import ar.edu.itba.paw.model.Tutor;

/** The links both tutor representations carry, built in one place. */
final class TutorLinks {

    private TutorLinks() {
    }

    static UriBuilder self(final UriInfo uriInfo, final Tutor tutor) {
        return uriInfo.getBaseUriBuilder().path(ApiPaths.TUTORS).path(String.valueOf(tutor.getId()));
    }

    /** The profile photo, or null without one: the fallback avatar is the SPA's call. */
    static URI image(final UriInfo uriInfo, final Tutor tutor) {
        final Long imageId = tutor.getProfileImageId();
        return imageId == null ? null
                : uriInfo.getBaseUriBuilder().path(ApiPaths.IMAGES).path(String.valueOf(imageId)).build();
    }
}
