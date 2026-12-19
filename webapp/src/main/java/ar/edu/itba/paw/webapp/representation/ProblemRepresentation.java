package ar.edu.itba.paw.webapp.representation;

import java.util.Collections;
import java.util.List;

/**
 * Every error of the API ({@link ApiMediaTypes#PROBLEM}): the HTTP status, a
 * stable code the SPA can tell apart, a translated title to show, and, for a
 * validation error, one entry per invalid field to show next to its input.
 */
// TODO(errors): align with the API-wide error format once it is agreed.
public class ProblemRepresentation {

    private int status;
    private String code;
    private String title;
    private List<FieldErrorRepresentation> errors = Collections.emptyList();

    public ProblemRepresentation() {
        // For MOXy.
    }

    public static ProblemRepresentation of(final int status, final String code, final String title,
            final List<FieldErrorRepresentation> errors) {
        final ProblemRepresentation representation = new ProblemRepresentation();
        representation.status = status;
        representation.code = code;
        representation.title = title;
        representation.errors = errors;
        return representation;
    }

    public int getStatus() { return status; }
    public void setStatus(final int status) { this.status = status; }

    public String getCode() { return code; }
    public void setCode(final String code) { this.code = code; }

    public String getTitle() { return title; }
    public void setTitle(final String title) { this.title = title; }

    public List<FieldErrorRepresentation> getErrors() { return errors; }
    public void setErrors(final List<FieldErrorRepresentation> errors) { this.errors = errors; }

    /** One invalid input: the request parameter or body field, and what is wrong with it. */
    public static class FieldErrorRepresentation {

        private String field;
        private String message;

        public FieldErrorRepresentation() {
            // For MOXy.
        }

        public FieldErrorRepresentation(final String field, final String message) {
            this.field = field;
            this.message = message;
        }

        public String getField() { return field; }
        public void setField(final String field) { this.field = field; }

        public String getMessage() { return message; }
        public void setMessage(final String message) { this.message = message; }
    }
}
