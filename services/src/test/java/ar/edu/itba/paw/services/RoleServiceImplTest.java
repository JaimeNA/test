package ar.edu.itba.paw.services;

import java.util.List;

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
        final List<String> roles = List.of(Role.STUDENT, Role.TUTOR);
        when(roleDao.findByUser(USER_ID)).thenReturn(roles);

        final List<String> found = roleService.findByUser(USER_ID);

        assertEquals(roles, found);
    }

    @Test
    void findByUserIsEmptyForAUserWithNoRoles() {
        when(roleDao.findByUser(USER_ID)).thenReturn(List.of());

        final List<String> found = roleService.findByUser(USER_ID);

        assertTrue(found.isEmpty());
    }
}
