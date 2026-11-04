package ar.edu.itba.paw.services;

import java.util.Set;

import ar.edu.itba.paw.model.Role;

public interface RoleService {

    /** Roles assigned to the user; empty for a user with none. */
    Set<Role> findByUser(long userId);

    /** Grants {@code role} to the user. Idempotent. */
    void assign(long userId, Role role);
    
    void remove(long userId, Role role);
}
