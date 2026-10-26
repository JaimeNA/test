package ar.edu.itba.paw.model;

/**
 * Role catalog, matching the {@code roles.role_name} rows seeded by
 * {@code schema.sql}. {@link #authority()} is the exact string stored there
 * and the one Spring Security / JSPs check with {@code hasRole(...)}.
 */
public enum Role {

    STUDENT,
    TUTOR,
    ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }

    public static Role fromAuthority(final String authority) {
        return valueOf(authority.substring("ROLE_".length()));
    }
}
