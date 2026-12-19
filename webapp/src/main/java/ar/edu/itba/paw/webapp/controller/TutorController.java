package ar.edu.itba.paw.webapp.controller;
 
import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;
 
import javax.ws.rs.BeanParam;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.core.UriInfo;
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
 
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.dto.TutorDTO;
import ar.edu.itba.paw.services.TutorService;
 
@Path("tutors")
@Component
public class TutorController {
 
    @Autowired
    private TutorService ts;
 
    @GET
    @Path("/{id}")
    @Produces(value = { MediaType.APPLICATION_JSON, })
    public Response getById(@PathParam("id") final long id) {
        final Tutor tutor = ts.getById(id);
        if (tutor != null) {
            return Response.ok(TutorDTO.fromTutor(tutor)).build();
        } else {
            return Response.status(Status.NOT_FOUND).build();
        }
    }
 
    @DELETE
    @Path("/{id}")
    @Produces(value = { MediaType.APPLICATION_JSON, })
    public Response deleteById(@PathParam("id") final long id) {
        ts.delete(id);
        return Response.noContent().build();
    }
 
}