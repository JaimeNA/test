package ar.edu.itba.paw.model.dto;

import java.time.OffsetDateTime;

import ar.edu.itba.paw.model.ReservationState;

/**
 * Combinable filters of the reservation listing. All are optional: the ones left null add no
 * clause to the SQL. A tutor's id is its user's id, so {@link #tutorId} is a user id too. A class
 * is in the {@code [from, to)} range when it starts in it.
 */
public class ReservationSearchCriteriaDTO {

    private final Long studentId;
    private final Long tutorId;
    private final ReservationState state;
    private final OffsetDateTime from;
    private final OffsetDateTime to;

    public ReservationSearchCriteriaDTO(final Long studentId, final Long tutorId, final ReservationState state,
                                        final OffsetDateTime from, final OffsetDateTime to) {
        this.studentId = studentId;
        this.tutorId = tutorId;
        this.state = state;
        this.from = from;
        this.to = to;
    }

    public Long getStudentId() { return studentId; }
    public Long getTutorId() { return tutorId; }
    public ReservationState getState() { return state; }
    public OffsetDateTime getFrom() { return from; }
    public OffsetDateTime getTo() { return to; }
}
