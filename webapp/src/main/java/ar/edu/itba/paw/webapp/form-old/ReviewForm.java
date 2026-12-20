package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import ar.edu.itba.paw.model.Review;

// rating is an unqualified NotNull/Min/Max, same convention as
// TutorProfileForm's hourlyRate — see its own comment for why the
// unqualified message code still resolves (T5.3).
/** The form behind "Your review" / "Edit your review" on a tutor's page. */
public class ReviewForm {

    @NotNull
    @Min(1)
    @Max(5)
    private Integer rating;

    @Size(max = 1000)
    private String comment;

    public static ReviewForm of(final Review review) {
        final ReviewForm form = new ReviewForm();
        form.setRating(review.getRating());
        form.setComment(review.getComment());
        return form;
    }

    public Integer getRating() { return rating; }
    public void setRating(final Integer rating) { this.rating = rating; }

    /**
     * A whitespace-only or empty comment normalizes to {@code null}, matching
     * how tutor-detail.jsp's {@code <c:if test="${not empty review.comment}">}
     * already expects "no comment" to be represented.
     */
    public String getComment() {
        if (comment == null) {
            return null;
        }
        final String trimmed = comment.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public void setComment(final String comment) { this.comment = comment; }
}
