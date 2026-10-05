package ar.edu.itba.paw.webapp.form;

/**
 * Which page of a tutor's reviews is showing, as it travels in the query
 * string. Normalized the same way as {@link TutorSearchForm#getPage()}.
 */
public class ReviewPageForm {

    private int reviewPage;

    /** A page below 1 shows the first one; a non-numeric value fails to bind (400). */
    public int getReviewPage() { return Math.max(reviewPage, 1); }
    public void setReviewPage(final int reviewPage) { this.reviewPage = reviewPage; }
}
