package ar.edu.itba.paw.webapp.form;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ar.edu.itba.paw.model.Page;

/**
 * Which page of each "my classes" tab is showing, as it travels in the query
 * string. Two independent pairs, normalized the same way as
 * {@link TutorSearchForm#getPage()}/{@link TutorSearchForm#getPageSize()}:
 * paginating one tab never resets the other's page (CLAUDE.md — la
 * paginación conserva los filtros activos).
 */
public class ClassesPageForm {

    private static final List<Integer> PAGE_SIZE_OPTIONS =
            Collections.unmodifiableList(Arrays.asList(Page.MIN_PAGE_SIZE, Page.DEFAULT_PAGE_SIZE, Page.MAX_PAGE_SIZE));

    private int studentPage;
    private int studentPageSize;
    private int tutorPage;
    private int tutorPageSize;

    /** A page out of range or unreadable shows the first one, never an error. */
    public int getStudentPage() { return Math.max(studentPage, 1); }
    public void setStudentPage(final int studentPage) { this.studentPage = studentPage; }

    public int getStudentPageSize() {
        if (studentPageSize < Page.MIN_PAGE_SIZE || studentPageSize > Page.MAX_PAGE_SIZE) {
            return Page.DEFAULT_PAGE_SIZE;
        }
        return studentPageSize;
    }
    public void setStudentPageSize(final int studentPageSize) { this.studentPageSize = studentPageSize; }

    public int getTutorPage() { return Math.max(tutorPage, 1); }
    public void setTutorPage(final int tutorPage) { this.tutorPage = tutorPage; }

    public int getTutorPageSize() {
        if (tutorPageSize < Page.MIN_PAGE_SIZE || tutorPageSize > Page.MAX_PAGE_SIZE) {
            return Page.DEFAULT_PAGE_SIZE;
        }
        return tutorPageSize;
    }
    public void setTutorPageSize(final int tutorPageSize) { this.tutorPageSize = tutorPageSize; }

    /** Page sizes the selector offers, all within what {@link Page} accepts. */
    public List<Integer> getPageSizeOptions() { return PAGE_SIZE_OPTIONS; }
}
