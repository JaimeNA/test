package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Page;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.TimeSlot;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorPublication;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.persistence.RoleDao;
import ar.edu.itba.paw.persistence.TutorDao;
import ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorServiceImplTest {

    private static final long USER_ID = 42L;
    private static final String EMAIL = "ana@mail.com";
    private static final String NAME = "Ana Pérez";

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
    private TutorDao tutorDao;

    @Mock
    private UserService userService;

    @Mock
    private ImageService imageService;

    @Mock
    private NeighborhoodService neighborhoodService;

    private RoleService roleService;
    private TutorServiceImpl tutorService;

    private static final Neighborhood PALERMO = new Neighborhood(22, "Palermo");

    @BeforeEach
    void setUp() {
        roleService = new RoleServiceImpl(new InMemoryRoleDao());
        tutorService = new TutorServiceImpl(tutorDao, userService, imageService, neighborhoodService, roleService);
    }

    private static TutorPublication publication() {
        return TutorPublication.builder()
                .name(NAME)
                .presentation("Clases de conversación.")
                .modalities(EnumSet.of(Modality.VIRTUAL))
                .hourlyRate(new BigDecimal("7000"))
                .languages(Collections.singletonList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1)))
                .availability(Arrays.asList(
                        new TimeSlot((short) 0, (short) 16),
                        new TimeSlot((short) 0, (short) 17)))
                .build();
    }

    private static TutorPublication presencialPublication(final Long neighborhoodId) {
        return TutorPublication.builder()
                .name(NAME)
                .presentation("Clases de conversación.")
                .modalities(EnumSet.of(Modality.PRESENCIAL))
                .neighborhoodId(neighborhoodId)
                .hourlyRate(new BigDecimal("7000"))
                .languages(Collections.singletonList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1)))
                .availability(Arrays.asList(
                        new TimeSlot((short) 0, (short) 16),
                        new TimeSlot((short) 0, (short) 17)))
                .build();
    }

    private static User user() {
        return new User(USER_ID, EMAIL, null, NAME, null, "es", "America/Argentina/Buenos_Aires",
                OffsetDateTime.now());
    }

    @Test
    void publishResuelveElBarrioElegidoYSeLoPasaAlDao() {
        final Tutor created = Tutor.builder(USER_ID).published(true).build();
        when(userService.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(neighborhoodService.findById(22)).thenReturn(Optional.of(PALERMO));
        when(tutorDao.createProfile(any(), any(), any(), anyBoolean(), anyShort(), any(), eq(PALERMO), any()))
                .thenReturn(created);

        assertEquals(created, tutorService.publish(USER_ID, presencialPublication(22L)));
    }

    @Test
    void publishFallaSiElBarrioElegidoNoEstaEnElCatalogo() {
        when(userService.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(neighborhoodService.findById(999)).thenReturn(Optional.empty());

        final NeighborhoodNotFoundException thrown = assertThrows(NeighborhoodNotFoundException.class,
                () -> tutorService.publish(USER_ID, presencialPublication(999L)));

        assertEquals(999, thrown.getNeighborhoodId());
    }

    @Test
    void publishIgnoraElBarrioSiElTutorEsSoloVirtual() {
        final TutorPublication virtualWithNeighborhood = TutorPublication.builder()
                .name(NAME).presentation("Clases.")
                .modalities(EnumSet.of(Modality.VIRTUAL))
                .neighborhoodId(22L)
                .hourlyRate(new BigDecimal("7000"))
                .languages(Collections.singletonList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1)))
                .build();
        final Tutor created = Tutor.builder(USER_ID).published(true).build();
        when(userService.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(tutorDao.createProfile(any(), any(), any(), anyBoolean(), anyShort(), any(), isNull(), any()))
                .thenReturn(created);

        // A virtual-only tutor: the neighborhood id is never resolved (findById is not stubbed).
        assertEquals(created, tutorService.publish(USER_ID, virtualWithNeighborhood));
    }

    @Test
    void publishGrantsRoleTutorToThePublishingUser() {
        when(userService.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(tutorDao.createProfile(any(), any(), any(), anyBoolean(), anyShort(), any(), any(), any()))
                .thenReturn(Tutor.builder(USER_ID).published(true).build());

        tutorService.publish(USER_ID, publication());

        assertTrue(roleService.findByUser(USER_ID).contains(Role.TUTOR));
    }

    @Test
    void publishFallaSiElUsuarioNoExiste() {
        when(userService.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> tutorService.publish(USER_ID, publication()));
    }

    @Test
    void searchDevuelveLaPaginaPedidaConElTotalDeResultados() {
        final TutorSearchCriteria criteria = TutorSearchCriteria.builder().page(2).pageSize(2).build();
        final List<Tutor> found = Arrays.asList(Tutor.builder(1L).build(), Tutor.builder(2L).build());
        when(tutorDao.count(criteria)).thenReturn(5);
        when(tutorDao.search(criteria)).thenReturn(found);

        final Page<Tutor> page = tutorService.search(criteria);

        assertEquals(found, page.getItems());
        assertEquals(5, page.getTotalItems());
        assertEquals(3, page.getTotalPages());
        assertEquals(2, page.getPage());
        assertTrue(page.isHasNext());
        assertTrue(page.isHasPrevious());
    }

    @Test
    void searchDevuelveUnaPaginaVaciaSiNingunTutorCumpleLosCriterios() {
        final TutorSearchCriteria criteria = TutorSearchCriteria.builder().build();
        when(tutorDao.count(criteria)).thenReturn(0);

        final Page<Tutor> page = tutorService.search(criteria);

        assertTrue(page.isEmpty());
        assertEquals(0, page.getTotalItems());
        assertEquals(0, page.getTotalPages());
        assertFalse(page.isHasNext());
    }

    @Test
    void getPublishedByIdDevuelveElPerfilPublicado() {
        final Tutor tutor = Tutor.builder(USER_ID).published(true).build();
        when(tutorDao.findPublishedById(USER_ID)).thenReturn(Optional.of(tutor));

        assertEquals(tutor, tutorService.getPublishedById(USER_ID));
    }

    @Test
    void getPublishedByIdFallaSiNoHayTutorPublicadoConEseId() {
        when(tutorDao.findPublishedById(USER_ID)).thenReturn(Optional.empty());

        final TutorNotFoundException thrown =
                assertThrows(TutorNotFoundException.class, () -> tutorService.getPublishedById(USER_ID));

        assertEquals(USER_ID, thrown.getTutorId());
    }
}
