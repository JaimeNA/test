package ar.edu.itba.paw.webapp.controller;

/**
 * Which side of their classes a user is looking at: the ones they booked from
 * a tutor, or the ones booked with them as one. A typed request parameter that
 * Spring converts, so an unknown tab answers 400 instead of silently opening
 * some default one.
 */
public enum ClassesTab {
    STUDENT,
    TUTOR
}
