package ar.edu.itba.paw.model.dto;

import ar.edu.itba.paw.model.ReservationState;

/**
 * Combinable filters of the reservation listing. All are optional: the ones left null add no
 * clause to the SQL. A tutor's id is its user's id, so {@link #tutorId} is a user id too.
 */
public class ReservationSearchCriteriaDTO {

    private final Long studentId;
    private final Long tutorId;
    private final ReservationState state;

    public ReservationSearchCriteriaDTO(final Long studentId, final Long tutorId, final ReservationState state) {
        this.studentId = studentId;
        this.tutorId = tutorId;
        this.state = state;
    }

    public Long getStudentId() { return studentId; }
    public Long getTutorId() { return tutorId; }
    public ReservationState getState() { return state; }
}
