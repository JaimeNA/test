package ar.edu.itba.paw.services;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.persistence.RoleDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

    private static final long USER_ID = 1L;

    @Mock
    private RoleDao roleDao;

    @InjectMocks
    private RoleServiceImpl roleService;

    @Test
    void findByUserReturnsTheRolesTheDaoHolds() {
        // Arrange
        final Set<Role> roles = EnumSet.of(Role.STUDENT, Role.TUTOR);
        when(roleDao.findByUser(USER_ID)).thenReturn(roles);

        // Act
        final Set<Role> found = roleService.findByUser(USER_ID);

        // Assert
        assertEquals(roles, found);
    }

    @Test
    void findByUserIsEmptyForAUserWithNoRoles() {
        // Arrange
        when(roleDao.findByUser(USER_ID)).thenReturn(EnumSet.noneOf(Role.class));

        // Act
        final Set<Role> found = roleService.findByUser(USER_ID);

        // Assert
        assertTrue(found.isEmpty());
    }
}
