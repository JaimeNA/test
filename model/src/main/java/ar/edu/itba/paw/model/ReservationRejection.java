package ar.edu.itba.paw.model;

/**
 * Why the domain turned a booking request down. The view resolves the message
 * from the value, so no layer has to parse an exception message to tell the
 * student what went wrong.
 */
public enum ReservationRejection {

    /** The span falls outside the weekly agenda the tutor published. */
    OUTSIDE_AVAILABILITY,

    /** Another active reservation already covers part of the span. */
    CONFLICT,

    /** The student is the tutor themselves. */
    SELF_BOOKING,

    /** The span starts before the current moment. */
    PAST_START,

    /** The tutor does not teach the requested language. */
    LANGUAGE_NOT_OFFERED,

    /** The span starts further ahead than the calendar the tutor page shows. */
    BOOKING_WINDOW_EXCEEDED,

    /** The student already has as many unanswered PENDING requests with this tutor as allowed. */
    TOO_MANY_PENDING_REQUESTS,

    /** The span lasts longer than {@code Reservation.MAX_DURATION_HOURS}. */
    MAX_DURATION_EXCEEDED
}
