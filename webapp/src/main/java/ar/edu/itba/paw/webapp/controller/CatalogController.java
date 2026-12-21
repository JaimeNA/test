package ar.edu.itba.paw.webapp.controller;

import java.util.List;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.Response;

import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ApiModality;
import ar.edu.itba.paw.webapp.representation.ApiPaths;
import ar.edu.itba.paw.webapp.representation.CatalogItemRepresentation;
import ar.edu.itba.paw.webapp.representation.TimeBandRepresentation;

/**
 * The fixed catalogs the SPA fills its pickers and filters with. They are the model's enums, so
 * they only change with a deploy: each one is public and cached for a day. Each is its own
 * collection under the root; Jersey merges this class with any other one on the root path.
 */
@Path("/")
@Component
public class CatalogController {

    @GET
    @Path(ApiPaths.LANGUAGES)
    @Produces(ApiMediaTypes.CATALOG_ITEM)
    public Response listLanguages() {
        return catalog(Language.values());
    }

    @GET
    @Path(ApiPaths.LEVELS)
    @Produces(ApiMediaTypes.CATALOG_ITEM)
    public Response listLevels() {
        return catalog(ProficiencyLevel.values());
    }

    @GET
    @Path(ApiPaths.CATEGORIES)
    @Produces(ApiMediaTypes.CATALOG_ITEM)
    public Response listCategories() {
        return catalog(TutorCategory.values());
    }

    @GET
    @Path(ApiPaths.MODALITIES)
    @Produces(ApiMediaTypes.CATALOG_ITEM)
    public Response listModalities() {
        return catalog(ApiModality.values());
    }

    @GET
    @Path(ApiPaths.TIME_BANDS)
    @Produces(ApiMediaTypes.TIME_BAND)
    public Response listTimeBands() {
        return Catalogs.cached(Response.ok(
                new GenericEntity<List<TimeBandRepresentation>>(TimeBandRepresentation.fromValues()) { }));
    }

    private static Response catalog(final Enum<?>[] values) {
        return Catalogs.cached(Response.ok(
                new GenericEntity<List<CatalogItemRepresentation>>(CatalogItemRepresentation.fromValues(values)) { }));
    }
}
