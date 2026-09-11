package ar.edu.itba.paw.model;

/**
 * Role name constants, matching the {@code roles.role_name} catalog seeded by
 * {@code schema.sql}. Centralized so "ROLE_STUDENT"/"ROLE_TUTOR" aren't
 * retyped as magic strings across persistence, services and webapp.
 */
public final class Role {

    public static final String STUDENT = "ROLE_STUDENT";
    public static final String TUTOR = "ROLE_TUTOR";

    private Role() {}
}
