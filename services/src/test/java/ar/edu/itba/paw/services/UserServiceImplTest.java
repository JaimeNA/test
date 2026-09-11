package ar.edu.itba.paw.services;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.persistence.RoleDao;
import ar.edu.itba.paw.persistence.UserDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final long USER_ID = 1L;
    private static final String EMAIL = "student@mail.com";
    private static final String NAME = "Ana";
    private static final String RAW_PASSWORD = "Str0ngPass!";
    private static final String HASHED_PASSWORD = "hashed";
    private static final String LOCALE = "es";

    /** Same fake-over-mock choice as RoleServiceImplTest: real state, no verify(). */
    private static final class InMemoryRoleDao implements RoleDao {
        private final Map<Long, List<String>> rolesByUser = new HashMap<>();

        @Override
        public List<String> findByUser(final long userId) {
            return new ArrayList<>(rolesByUser.getOrDefault(userId, List.of()));
        }

        @Override
        public void assign(final long userId, final String roleName) {
            rolesByUser.computeIfAbsent(userId, k -> new ArrayList<>()).add(roleName);
        }
    }

    @Mock
    private UserDao userDao;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    private RoleService roleService;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        roleService = new RoleServiceImpl(new InMemoryRoleDao());
        userService = new UserServiceImpl(userDao, passwordEncoder, emailService, roleService);
    }

    private User persistedUser() {
        return new User(USER_ID, EMAIL, HASHED_PASSWORD, NAME, null, LOCALE, "America/Argentina/Buenos_Aires",
                OffsetDateTime.now());
    }

    @Test
    void createGrantsRoleStudentToTheNewUser() {
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE)).thenReturn(persistedUser());

        final User created = userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE);

        assertTrue(roleService.findByUser(created.getUserId()).contains(Role.STUDENT));
    }

    @Test
    void createStillThrowsOnDuplicateEmailAndGrantsNoRole() {
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        when(userDao.create(EMAIL, NAME, HASHED_PASSWORD, LOCALE)).thenThrow(new DuplicateKeyException("dup"));

        assertThrows(EmailAlreadyRegisteredException.class,
                () -> userService.create(EMAIL, NAME, RAW_PASSWORD, LOCALE));
        assertEquals(List.of(), roleService.findByUser(USER_ID));
    }
}
