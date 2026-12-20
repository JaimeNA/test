package ar.edu.itba.paw.model;

import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Convert;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import ar.edu.itba.paw.model.converter.RoleAuthorityConverter;

/**
 * Catalog entity for the {@code roles} table, allowing {@link User} to map
 * {@code user_roles} as a standard JPA {@code @ManyToMany} association.
 */
@Entity
@Table(name = "roles")
public class RoleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "role_id")
    private long roleId;

    @Convert(converter = RoleAuthorityConverter.class)
    @Column(name = "role_name", length = 50, nullable = false, unique = true)
    private Role role;

    protected RoleEntity() {
        // For Hibernate.
    }

    public RoleEntity(final Role role) {
        this.role = role;
    }

    public long getRoleId() {
        return roleId;
    }

    public Role getRole() {
        return role;
    }

    // Natural immutable unique key (roles.role_name): works for both managed rows and transient test fixtures.
    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof RoleEntity)) return false;
        return getRole() == ((RoleEntity) o).getRole();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getRole());
    }
}
