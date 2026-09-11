package ar.edu.itba.paw.services;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ar.edu.itba.paw.persistence.RoleDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleServiceImplTest {

    private static final long USER_ID = 1L;

    /**
     * In-memory fake instead of a Mockito mock: asserting through it exercises
     * real state, not recorded interactions (CLAUDE.md forbids Mockito.verify()
     * for behavior it doesn't otherwise expose).
     */
    private static final class InMemoryRoleDao implements RoleDao {
        private final Map<Long, List<String>> rolesByUser = new HashMap<>();

        @Override
        public List<String> findByUser(final long userId) {
            return new ArrayList<>(rolesByUser.getOrDefault(userId, List.of()));
        }

        @Override
        public void assign(final long userId, final String roleName) {
            final List<String> roles = rolesByUser.computeIfAbsent(userId, k -> new ArrayList<>());
            if (!roles.contains(roleName)) {
                roles.add(roleName);
            }
        }
    }

    private RoleDao roleDao;
    private RoleServiceImpl roleService;

    @BeforeEach
    void setUp() {
        roleDao = new InMemoryRoleDao();
        roleService = new RoleServiceImpl(roleDao);
    }

    @Test
    void findByUserIsEmptyForAUserWithNoRoles() {
        assertTrue(roleService.findByUser(USER_ID).isEmpty());
    }

    @Test
    void assignMakesTheRoleShowUpInFindByUser() {
        roleService.assign(USER_ID, "ROLE_STUDENT");

        assertEquals(List.of("ROLE_STUDENT"), roleService.findByUser(USER_ID));
    }

    @Test
    void assignTwiceDoesNotDuplicateTheRole() {
        roleService.assign(USER_ID, "ROLE_STUDENT");
        roleService.assign(USER_ID, "ROLE_STUDENT");

        assertEquals(1, roleService.findByUser(USER_ID).size());
    }
}
