package ar.edu.itba.paw.webapp.providers;

import java.util.List;
import java.util.stream.Collectors;

import javax.ws.rs.core.Response;
import javax.validation.ConstraintViolation;
import javax.validation.Path;
import javax.validation.ConstraintViolationException;
import javax.ws.rs.ext.Provider;
import javax.ws.rs.ext.ExceptionMapper;

import ar.edu.itba.paw.model.dto.ErrorDTO;

@Provider
public class ConstraintViolationMapper implements ExceptionMapper<ConstraintViolationException> {

    @Override
    public Response toResponse(ConstraintViolationException exception) {
        List<ErrorDTO> errors = exception.getConstraintViolations().stream()
            .map(v -> {
                String fieldName = null;

                for(Path.Node node : v.getPropertyPath()) {
                    fieldName = node.getName(); 
                }

                if (fieldName == null) {
                    fieldName = v.getPropertyPath().toString();
                }

                return new ErrorDTO(fieldName, v.getMessage());
            }).collect(Collectors.toList());
        return Response.status(Response.Status.BAD_REQUEST).entity(errors).build();
    }

}