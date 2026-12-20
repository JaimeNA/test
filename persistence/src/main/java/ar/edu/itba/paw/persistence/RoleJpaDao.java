package ar.edu.itba.paw.persistence;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.RoleEntity;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;

/**
 * Manages {@code roles} and {@code user_roles} through JPA entities and JPQL.
 */
@Repository
public class RoleJpaDao implements RoleDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Set<Role> findByUser(final long userId) {
        final List<Role> roles = em.createQuery(
                        "SELECT r.role FROM User u JOIN u.roleEntities r WHERE u.userId = :userId", Role.class)
                .setParameter("userId", userId)
                .getResultList();
        return roles.isEmpty() ? EnumSet.noneOf(Role.class) : EnumSet.copyOf(roles);
    }

    @Override
    public PageDTO<Long> findUserIdsByRole(final Role role, final int page, final int pageSize) {
        final Long total = em.createQuery(
                        "SELECT COUNT(u) FROM User u JOIN u.roleEntities r WHERE r.role = :role", Long.class)
                .setParameter("role", role)
                .getSingleResult();

        final List<Long> ids = em.createQuery(
                        "SELECT u.userId FROM User u JOIN u.roleEntities r WHERE r.role = :role ORDER BY u.userId",
                        Long.class)
                .setParameter("role", role)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        return new PageDTO<>(ids, page, pageSize, total.intValue());
    }

    @Override
    public void assign(final long userId, final Role role) {
        final User user = em.find(User.class, userId);
        if (user == null) {
            return;
        }
        findRoleEntity(role).ifPresent(user::addRole);
    }

    @Override
    public void remove(final long userId, final Role role) {
        final User user = em.find(User.class, userId);
        if (user == null) {
            return;
        }
        findRoleEntity(role).ifPresent(user::removeRole);
    }

    private Optional<RoleEntity> findRoleEntity(final Role role) {
        return em.createQuery("FROM RoleEntity r WHERE r.role = :role", RoleEntity.class)
                .setParameter("role", role)
                .getResultList()
                .stream()
                .findFirst();
    }
}
