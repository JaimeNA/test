package ar.edu.itba.paw.persistence;

import java.util.List;

/**
 * Sole owner of {@code roles} and {@code user_roles}: reads and writes the
 * bridge table. {@code roles} itself is a catalog seeded by {@code schema.sql}
 * (see {@link #findByUser}'s join), never written by the application.
 */
public interface RoleDao {

    /** Role names assigned to the user, e.g. {@code ["ROLE_STUDENT"]}. */
    List<String> findByUser(long userId);

    /**
     * Grants {@code roleName} to the user. Idempotent: assigning a role the
     * user already has is a no-op, never a duplicate row or an exception.
     */
    void assign(long userId, String roleName);
}
