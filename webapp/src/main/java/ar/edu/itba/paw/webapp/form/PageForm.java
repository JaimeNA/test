package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Min;

/**
 * Which page of a listing with no other filters is showing, as it travels in
 * the query string. Validated the same way as {@link TutorSearchForm#getPage()}.
 */
public class PageForm {

    /** A page below 1 or a non-numeric value is a 400. */
    @Min(1)
    private int page = 1;

    public int getPage() { return page; }
    public void setPage(final int page) { this.page = page; }
}
