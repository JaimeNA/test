package ar.edu.itba.paw.persistence;

import java.util.Set;

import ar.edu.itba.paw.model.Role;

/**
 * Sole owner of {@code roles} and {@code user_roles}: reads and writes the
 * bridge table. {@code roles} itself is a catalog seeded by {@code schema.sql}
 * (see {@link #findByUser}'s join), never written by the application.
 */
public interface RoleDao {

    /** Roles assigned to the user; empty for a user with none. */
    Set<Role> findByUser(long userId);

    /**
     * Grants {@code role} to the user. Idempotent: assigning a role the
     * user already has is a no-op, never a duplicate row or an exception.
     */
    void assign(long userId, Role role);

    void remove(long userId, Role role);
}
