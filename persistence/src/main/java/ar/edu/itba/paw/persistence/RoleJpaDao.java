package ar.edu.itba.paw.persistence;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.dto.PageDTO;

/**
 * Sole owner of {@code roles} and {@code user_roles}: reads and writes the
 * bridge table. Native SQL because neither table is an entity: a role is the
 * {@link Role} enum, and {@code user_roles} stores the catalog's generated
 * {@code role_id}, which differs between databases, so it can only be reached
 * by joining on {@code role_name}.
 */
@Repository
public class RoleJpaDao implements RoleDao {

    private static final String SELECT_BY_USER =
            "SELECT r.role_name FROM roles r "
                    + "JOIN user_roles ur ON ur.role_id = r.role_id "
                    + "WHERE ur.user_id = :userId";

    private static final String REMOVE =
        "DELETE FROM user_roles "
        + "WHERE user_id = :userId "
        + "AND role_id = (SELECT r.role_id FROM roles r WHERE r.role_name = :roleName)";

    // No ON CONFLICT: HSQLDB (used in tests, sql.syntax_pgs=true) doesn't
    // support it even in Postgres syntax mode. WHERE NOT EXISTS is idempotent
    // in both engines, same pattern as the catalog seeds in data.sql.
    private static final String ASSIGN =
            "INSERT INTO user_roles (user_id, role_id) "
                    + "SELECT :userId, r.role_id FROM roles r "
                    + "WHERE r.role_name = :roleName "
                    + "AND NOT EXISTS ("
                    + "  SELECT 1 FROM user_roles ur "
                    + "  WHERE ur.user_id = :userId AND ur.role_id = r.role_id"
                    + ")";

    private static final String USER_IDS_FROM_WHERE =
            "FROM user_roles ur JOIN roles r ON r.role_id = ur.role_id WHERE r.role_name = :roleName";

    @PersistenceContext
    private EntityManager em;

    @Override
    public Set<Role> findByUser(final long userId) {
        @SuppressWarnings("unchecked")
        final List<String> authorities = em.createNativeQuery(SELECT_BY_USER)
                .setParameter("userId", userId)
                .getResultList();

        final Set<Role> roles = EnumSet.noneOf(Role.class);
        authorities.forEach(authority -> roles.add(Role.fromAuthority(authority)));
        return roles;
    }

    @Override
    public PageDTO<Long> findUserIdsByRole(final Role role, final int page, final int pageSize) {
        final Number total = (Number) em.createNativeQuery("SELECT COUNT(*) " + USER_IDS_FROM_WHERE)
                .setParameter("roleName", role.authority())
                .getSingleResult();

        @SuppressWarnings("unchecked")
        final List<Number> ids = em.createNativeQuery(
                        "SELECT ur.user_id " + USER_IDS_FROM_WHERE + " ORDER BY ur.user_id")
                .setParameter("roleName", role.authority())
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        return new PageDTO<>(ids.stream().map(Number::longValue).toList(), page, pageSize, total.intValue());
    }

    @Override
    public void assign(final long userId, final Role role) {
        em.createNativeQuery(ASSIGN)
                .setParameter("userId", userId)
                .setParameter("roleName", role.authority())
                .executeUpdate();
    }
	
	@Override
	public void remove(final long userId, final Role role) {
		em.createNativeQuery(REMOVE)
				.setParameter("userId", userId)
				.setParameter("roleName", role.authority())
				.executeUpdate();
	}
}
