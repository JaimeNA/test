package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.ws.rs.QueryParam;

import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.RecurringReservationSearchCriteriaDTO;

/**
 * The query string of {@code GET /recurring-reservations}, injected with {@code @BeanParam}.
 * {@code student} and {@code tutor} are user ids (a tutor's id is its user's id); which of them a
 * caller may ask for is the resource's access rule, not this form's.
 */
public class RecurringReservationSearchForm {

    @QueryParam("student")
    private Long student;

    @QueryParam("tutor")
    private Long tutor;

    @QueryParam("state")
    private ReservationState state;

    /** A page past the last one is an empty list, not an error. */
    @QueryParam("page")
    @Min(1)
    private Integer page;

    @QueryParam("pageSize")
    @Min(1)
    @Max(PageDTO.MAX_PAGE_SIZE)
    private Integer pageSize;

    /** Read by the access rule. */
    public Long getStudent() {
        return student;
    }

    /** Read by the access rule. */
    public Long getTutor() {
        return tutor;
    }

    public int getPage() {
        return page == null ? 1 : page;
    }

    public int getPageSize() {
        return pageSize == null ? PageDTO.DEFAULT_PAGE_SIZE : pageSize;
    }

    public RecurringReservationSearchCriteriaDTO toCriteria() {
        return new RecurringReservationSearchCriteriaDTO(student, tutor, state);
    }
}
