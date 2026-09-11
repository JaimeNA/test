package ar.edu.itba.paw.services;

import java.util.List;

public interface RoleService {

    /** Role names assigned to the user, e.g. {@code ["ROLE_STUDENT"]}. */
    List<String> findByUser(long userId);

    /** Grants {@code roleName} to the user. Idempotent. */
    void assign(long userId, String roleName);
}
