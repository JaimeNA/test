package ar.edu.itba.paw.webapp.controller;

import java.net.URI;

import javax.validation.Valid;
import javax.ws.rs.BeanParam;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.services.ImageService;
import ar.edu.itba.paw.webapp.form.ImageForm;
import ar.edu.itba.paw.webapp.representation.ApiPaths;

/**
 * Uploaded images (profile photos). They are public, and an image never changes under its URI:
 * a new photo is a new image, so each one is cached for a year without revalidating.
 */
@Path(ApiPaths.IMAGES)
@Component
public class ImageController {

    private static final String CACHE_FOREVER = "public, max-age=31536000, immutable";

    private final ImageService imageService;

    @Autowired
    public ImageController(final ImageService imageService) {
        this.imageService = imageService;
    }

    /** The image's bytes, with the type they were recognized as when uploaded. */
    @GET
    @Path("{id}")
    public Response getById(@PathParam("id") final long id) {
        final Image image = imageService.getById(id);
        return Response.ok(image.getBytes(), image.getContentType())
                .header(HttpHeaders.CACHE_CONTROL, CACHE_FOREVER)
                .build();
    }

    /** Stores an image; it is linked from elsewhere afterwards (a profile photo). */
    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response upload(@Valid @BeanParam final ImageForm form, @Context final UriInfo uriInfo) {
        final Image image = imageService.store(form.toContent());
        final URI self = uriInfo.getBaseUriBuilder().path(ApiPaths.IMAGES)
                .path(String.valueOf(image.getImageId())).build();
        return Response.created(self).build();
    }
}
