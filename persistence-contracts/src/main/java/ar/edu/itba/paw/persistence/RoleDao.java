package ar.edu.itba.paw.persistence;

import java.util.Set;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;

/**
 * Sole owner of {@code roles} and {@code user_roles}: reads and writes the
 * bridge table. {@code roles} itself is a catalog seeded by {@code data.sql}
 * (see {@link #findByUser}'s join), never written by the application.
 */
public interface RoleDao {

    /** Roles assigned to the user; empty for a user with none. */
    Set<Role> findByUser(long userId);

    /**
     * Grants {@code role} to the managed user. Idempotent: assigning a role the
     * user already has is a no-op, never a duplicate row or an exception.
     */
    void assign(User user, Role role);

    void remove(long userId, Role role);

    /** One page (1-based) of the ids of the users holding {@code role}, ordered by id ascending. */
    PageDTO<Long> findUserIdsByRole(Role role, int page, int pageSize);
}
