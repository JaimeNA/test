package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotNull;

/**
 * The body of {@code PATCH /tutors/{id}} (a JSON merge patch): publishing the
 * profile or pausing it is the one field that changes on its own.
 */
public class TutorPatchForm {

    @NotNull
    private Boolean published;

    public TutorPatchForm() {
        // For MOXy.
    }

    public Boolean getPublished() { return published; }
    public void setPublished(final Boolean published) { this.published = published; }
}
