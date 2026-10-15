package ar.edu.itba.paw.webapp.form;

import ar.edu.itba.paw.model.dto.PageDTO;

/**
 * Which page of each "my classes" tab is showing, as it travels in the query
 * string. Two independent pairs, normalized the same way as
 * {@link TutorSearchForm#getPage()}: paginating one tab never resets the
 * other's page (AGENTS.md — pagination keeps the active filters).
 * Page size is fixed for now: no selector, and no query param can override it.
 */
public class ClassesPageForm {

    private int studentPage;
    private int tutorPage;

    /** A page out of range or unreadable shows the first one, never an error. */
    public int getStudentPage() { return Math.max(studentPage, 1); }
    public void setStudentPage(final int studentPage) { this.studentPage = studentPage; }

    public int getStudentPageSize() { return PageDTO.DEFAULT_PAGE_SIZE; }

    public int getTutorPage() { return Math.max(tutorPage, 1); }
    public void setTutorPage(final int tutorPage) { this.tutorPage = tutorPage; }

    public int getTutorPageSize() { return PageDTO.DEFAULT_PAGE_SIZE; }
}
