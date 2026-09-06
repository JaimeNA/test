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

    /** The student email is the tutor's own. */
    EMAIL_IS_TUTOR,

    /** The span starts before the current moment. */
    PAST_START,

    /** The tutor does not teach the requested language. */
    LANGUAGE_NOT_OFFERED
}
