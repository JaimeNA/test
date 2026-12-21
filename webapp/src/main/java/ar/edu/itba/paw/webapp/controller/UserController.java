package ar.edu.itba.paw.webapp.controller;
 
import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Optional;
 
import javax.ws.rs.BeanParam;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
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
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
 
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
 
import ar.edu.itba.paw.webapp.form.ForgotPasswordForm;
import ar.edu.itba.paw.webapp.form.ResetPasswordForm;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.UserDTO;
import ar.edu.itba.paw.model.TokenType;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.services.TokenService;
import ar.edu.itba.paw.webapp.representation.ApiMediaTypes;
import ar.edu.itba.paw.webapp.representation.ApiPaths;

 
@Path(ApiPaths.USERS)
@Component
public class UserController {
 
    @Autowired
    private UserService us;
 
    @Autowired
    private TokenService ts;

    // FIXME: If tutor data has a user, then we need the user to be public
    @GET
    @Path("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasPermission(#id, 'user', 'self')")
    public Response getById(@PathParam("id") final long id) {
        final Optional<User> user = us.findById(id);
        if (user.isPresent()) {
            return Response.ok(UserDTO.fromUser(user.get())).build();
        } else {
            return Response.status(Status.NOT_FOUND).build();
        }
    }

    @POST 
    @Consumes(ApiMediaTypes.USER_FORGOT_PASSWORD)
    public Response createPasswordResetToken(@Valid @NotNull ForgotPasswordForm forgotPasswordForm) {
        
        ts.createTokenForUser(forgotPasswordForm.getEmail(), TokenType.RESET_PASSWORD);
        return Response.accepted().build();
    }
 
    @PUT 
    @Path("/{id}")
    @PreAuthorize("hasPermission(#id, 'user', 'self')") // Only the user can change its own password
    @Consumes(ApiMediaTypes.USER_RESET_PASSWORD)
    public Response resetPassword(
        @PathParam("id") final long id,
        @Valid @NotNull ResetPasswordForm resetPasswordForm
        ) {
        
        us.changePassword(id, resetPasswordForm.getPassword());

        return Response.noContent().build();
    }
 
}