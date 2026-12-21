package ar.edu.itba.paw.webapp.controller;

import java.net.URI;

import javax.validation.Valid;
import javax.ws.rs.BeanParam;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.auth.CurrentUser;
import ar.edu.itba.paw.webapp.form.CertificateForm;
import ar.edu.itba.paw.webapp.representation.ApiPaths;

/**
 * The files tutors upload as proof of level, one per language they offer. A tutor's languages
 * link to theirs. A new file is a new certificate, with a new id: the old one is deleted.
 */
@Path(ApiPaths.CERTIFICATES)
@Component
public class CertificateController {

    /** Its bytes never change under its id, but who may see it does (a paused profile): private. */
    private static final String CACHE_PRIVATE_HOUR = "private, max-age=3600";

    private final TutorService tutorService;
    private final CurrentUser currentUser;

    @Autowired
    public CertificateController(final TutorService tutorService, final CurrentUser currentUser) {
        this.tutorService = tutorService;
        this.currentUser = currentUser;
    }

    /** Uploads the signed-in tutor's certificate for one of their languages, replacing the one it had. */
    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response upload(@Valid @BeanParam final CertificateForm form, @Context final UriInfo uriInfo) {
        final long tutorId = currentUser.id().orElseThrow(IllegalStateException::new);
        final Certificate certificate = tutorService.uploadCertificate(tutorId, form.getLanguage(), form.toContent());
        final URI self = uriInfo.getBaseUriBuilder().path(ApiPaths.CERTIFICATES)
                .path(String.valueOf(certificate.getCertificateId())).build();
        return Response.created(self).build();
    }

    /** The file, with the type it was recognized as. Visible as its tutor's profile is. */
    @GET
    @Path("{id:\\d+}")
    public Response getById(@PathParam("id") final long id) {
        final Certificate certificate = tutorService.getCertificate(id, currentUser.get().orElse(null));
        return Response.ok(certificate.getBytes(), certificate.getContentType())
                .header(HttpHeaders.CACHE_CONTROL, CACHE_PRIVATE_HOUR)
                .build();
    }

    /** Removed by its tutor, or rejected by an admin (who mails the tutor through the service). */
    @DELETE
    @Path("{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN') or hasPermission(#id, 'certificate', 'owner')")
    public Response delete(@PathParam("id") final long id) {
        tutorService.deleteCertificate(id, currentUser.get().orElseThrow(IllegalStateException::new));
        return Response.noContent().build();
    }
}
