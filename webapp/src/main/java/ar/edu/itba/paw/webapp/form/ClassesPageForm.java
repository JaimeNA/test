package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Min;

import ar.edu.itba.paw.model.dto.PageDTO;

/**
 * Which page of each "my classes" tab is showing, as it travels in the query
 * string. Two independent pairs, validated the same way as
 * {@link TutorSearchForm#getPage()}: paginating one tab never resets the
 * other's page (AGENTS.md — pagination keeps the active filters).
 * Page size is fixed for now: no selector, and no query param can override it.
 */
public class ClassesPageForm {

    /** A page below 1 or a non-numeric value is a 400. */
    @Min(1)
    private int studentPage = 1;
    @Min(1)
    private int tutorPage = 1;

    @Min(1)
    private int studentRecurringPage = 1;
    @Min(1)
    private int tutorRecurringPage = 1;
    
    public int getStudentPage() { return studentPage; }
    public void setStudentPage(final int studentPage) { this.studentPage = studentPage; }

    
    public int getStudentRecurringPage() { return studentRecurringPage; }
    public void setStudentRecurringPage(final int studentRecurringPage) { this.studentRecurringPage = studentRecurringPage; }

    public int getStudentPageSize() { return PageDTO.DEFAULT_PAGE_SIZE; }

    public int getTutorPage() { return tutorPage; }
    public void setTutorPage(final int tutorPage) { this.tutorPage = tutorPage; }

    public int getTutorRecurringPage() { return tutorRecurringPage; }
    public void setTutorRecurringPage(final int tutorRecurringPage) { this.tutorRecurringPage = tutorRecurringPage; }

    public int getTutorPageSize() { return PageDTO.DEFAULT_PAGE_SIZE; }
    
    public int getStudentRecurringPageSize() {
        return PageDTO.DEFAULT_PAGE_SIZE;
    }

    public int getTutorRecurringPageSize() {
        return PageDTO.DEFAULT_PAGE_SIZE;
    }
}
