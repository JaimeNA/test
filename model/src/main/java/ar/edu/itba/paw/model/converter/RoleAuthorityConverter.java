package ar.edu.itba.paw.model.converter;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

import ar.edu.itba.paw.model.Role;

/**
 * Stores a {@link Role} as its Spring Security authority string
 * ({@code ROLE_STUDENT}, {@code ROLE_TUTOR}, {@code ROLE_ADMIN}), matching
 * {@code roles.role_name}.
 */
@Converter
public class RoleAuthorityConverter implements AttributeConverter<Role, String> {

    @Override
    public String convertToDatabaseColumn(final Role role) {
        return role == null ? null : role.authority();
    }

    @Override
    public Role convertToEntityAttribute(final String authority) {
        return authority == null ? null : Role.fromAuthority(authority);
    }
}
