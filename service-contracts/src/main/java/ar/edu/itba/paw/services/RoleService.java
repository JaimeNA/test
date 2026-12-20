package ar.edu.itba.paw.services;

import java.util.Set;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;

public interface RoleService {

    /** Roles assigned to the user; empty for a user with none. */
    Set<Role> findByUser(long userId);

    /** Grants {@code role} to the managed user. Idempotent. */
    void assign(User user, Role role);

    void remove(long userId, Role role);

    /** One page of the ids of the users holding {@code role}, ordered by user id. */
    PageDTO<Long> findUserIdsByRole(Role role, int page, int pageSize);
}
