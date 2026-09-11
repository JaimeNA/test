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
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.ImageFormat;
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
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.persistence.RoleDao;
import ar.edu.itba.paw.persistence.TutorDao;
import ar.edu.itba.paw.model.exceptions.AlreadyTutorException;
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

    /**
     * Same fake-over-mock choice as UserServiceImplTest: real state, no
     * verify(). Only used by the updateProfile tests below — they need to
     * read back what tutorDao ended up holding (e.g. "did it keep the old
     * photo id"), not just a stubbed return value.
     */
    private static final class InMemoryTutorDao implements TutorDao {
        private Tutor profile;
        private List<LanguageOffer> languages = Collections.emptyList();
        private List<WeeklyTimeRange> availability = Collections.emptyList();

        @Override
        public Tutor createProfile(final User user, final String headline, final String presentation,
                                   final boolean published, final short minutesPerClass,
                                   final Set<Modality> modalities, final Neighborhood neighborhood,
                                   final Long profileImageId) {
            profile = Tutor.builder(user.getUserId()).user(user).headline(headline).presentation(presentation)
                    .published(published).minutesPerClass(minutesPerClass).modalities(modalities)
                    .neighborhood(neighborhood).profileImageId(profileImageId).createdAt(OffsetDateTime.now())
                    .build();
            return profile;
        }

        @Override
        public void createLanguages(final long tutorId, final List<LanguageOffer> offers,
                                    final BigDecimal hourlyRate, final String currency) {
            this.languages = offers;
        }

        @Override
        public void createAvailability(final long tutorId, final List<WeeklyTimeRange> ranges) {
            this.availability = ranges;
        }

        @Override
        public void updateProfile(final long tutorId, final String headline, final String presentation,
                                  final Set<Modality> modalities, final Neighborhood neighborhood,
                                  final Long profileImageId) {
            profile = Tutor.builder(tutorId).user(profile.getUser()).headline(headline).presentation(presentation)
                    .published(profile.isPublished()).minutesPerClass(profile.getMinutesPerClass())
                    .modalities(modalities).neighborhood(neighborhood).profileImageId(profileImageId)
                    .createdAt(profile.getCreatedAt()).languages(profile.getLanguages())
                    .availability(profile.getAvailability()).build();
        }

        @Override
        public void updateLanguages(final long tutorId, final List<LanguageOffer> offers,
                                    final BigDecimal hourlyRate, final String currency) {
            this.languages = offers;
        }

        @Override
        public void updateAvailability(final long tutorId, final List<WeeklyTimeRange> ranges) {
            this.availability = ranges;
        }

        @Override
        public List<Tutor> search(final TutorSearchCriteria criteria) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public int count(final TutorSearchCriteria criteria) {
            throw new UnsupportedOperationException("not needed by these tests");
        }

        @Override
        public Optional<Tutor> findPublishedById(final long tutorId) {
            return Optional.ofNullable(profile);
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

    /**
     * A freshly published tutor profile starts out looking like the account:
     * same photo, until the tutor uploads a different one for it.
     */
    @Test
    void publishDefaultsToTheAccountsPhotoWhenNoneIsUploaded() {
        final User userWithPhoto = new User(USER_ID, EMAIL, null, NAME, null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now(), 42L, null);
        when(userService.findById(USER_ID)).thenReturn(Optional.of(userWithPhoto));
        final InMemoryTutorDao fakeDao = new InMemoryTutorDao();
        final TutorServiceImpl service = serviceWithFakeDao(fakeDao);

        service.publish(USER_ID, publication());

        assertEquals(42L, fakeDao.profile.getProfileImageId());
    }

    @Test
    void publishUsesTheUploadedPhotoInsteadOfTheAccountsWhenOneIsGiven() {
        final User userWithPhoto = new User(USER_ID, EMAIL, null, NAME, null, "es",
                "America/Argentina/Buenos_Aires", OffsetDateTime.now(), 42L, null);
        when(userService.findById(USER_ID)).thenReturn(Optional.of(userWithPhoto));
        final InMemoryTutorDao fakeDao = new InMemoryTutorDao();
        final TutorServiceImpl service = serviceWithFakeDao(fakeDao);
        final byte[] photoBytes = {1, 2, 3};
        when(imageService.store(photoBytes)).thenReturn(new Image(99L, photoBytes, ImageFormat.PNG));
        final TutorPublication withPhoto = TutorPublication.builder()
                .presentation("Clases.").modalities(EnumSet.of(Modality.VIRTUAL))
                .hourlyRate(new BigDecimal("7000"))
                .languages(Collections.singletonList(new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1)))
                .availability(Collections.singletonList(new TimeSlot((short) 0, (short) 16)))
                .profilePhoto(photoBytes)
                .build();

        service.publish(USER_ID, withPhoto);

        assertEquals(99L, fakeDao.profile.getProfileImageId());
    }

    @Test
    void publishIgnoraElBarrioSiElTutorEsSoloVirtual() {
        final TutorPublication virtualWithNeighborhood = TutorPublication.builder()
                .presentation("Clases.")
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

    // Regression test: tutor_profiles.tutor_id is the user's own id (no
    // surrogate), so publishing twice used to reach the DAO and crash with a
    // DuplicateKeyException (500) instead of a domain error the webapp could
    // map to a friendly redirect. See AlreadyTutorException.
    @Test
    void publishFallaSiElUsuarioYaTieneUnPerfilDeTutor() {
        when(userService.findById(USER_ID)).thenReturn(Optional.of(user()));
        when(tutorDao.findPublishedById(USER_ID))
                .thenReturn(Optional.of(Tutor.builder(USER_ID).published(true).build()));

        final AlreadyTutorException thrown = assertThrows(AlreadyTutorException.class,
                () -> tutorService.publish(USER_ID, publication()));

        assertEquals(USER_ID, thrown.getUserId());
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

    private TutorServiceImpl serviceWithFakeDao(final InMemoryTutorDao fakeDao) {
        return new TutorServiceImpl(fakeDao, userService, imageService, neighborhoodService, roleService);
    }

    private InMemoryTutorDao daoWithExistingProfile(final Long existingProfileImageId) {
        final InMemoryTutorDao fakeDao = new InMemoryTutorDao();
        fakeDao.createProfile(user(), null, "Presentacion vieja", true, (short) 60,
                EnumSet.of(Modality.VIRTUAL), null, existingProfileImageId);
        return fakeDao;
    }

    @Test
    void updateProfileReplacesPresentationModalitiesLanguagesAndAvailability() {
        final InMemoryTutorDao fakeDao = daoWithExistingProfile(null);
        final TutorServiceImpl service = serviceWithFakeDao(fakeDao);

        final Tutor updated = service.updateProfile(USER_ID, publication());

        assertEquals("Clases de conversación.", updated.getPresentation());
        assertEquals(EnumSet.of(Modality.VIRTUAL), fakeDao.profile.getModalities());
        assertEquals(1, fakeDao.languages.size());
        assertEquals(Language.EN, fakeDao.languages.get(0).getLanguage());
        assertFalse(fakeDao.availability.isEmpty());
    }

    @Test
    void updateProfileKeepsTheExistingPhotoWhenNoneIsGiven() {
        final InMemoryTutorDao fakeDao = daoWithExistingProfile(5L);
        final TutorServiceImpl service = serviceWithFakeDao(fakeDao);

        service.updateProfile(USER_ID, publication());

        assertEquals(5L, fakeDao.profile.getProfileImageId());
    }

    @Test
    void updateProfileStoresANewPhotoWhenOneIsGiven() {
        final InMemoryTutorDao fakeDao = daoWithExistingProfile(5L);
        final TutorServiceImpl service = serviceWithFakeDao(fakeDao);
        final byte[] photoBytes = {1, 2, 3};
        final TutorPublication withPhoto = TutorPublication.builder()
                .presentation("Clases.").modalities(EnumSet.of(Modality.VIRTUAL))
                .hourlyRate(new BigDecimal("7000"))
                .languages(Collections.singletonList(new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1)))
                .availability(Collections.singletonList(new TimeSlot((short) 0, (short) 16)))
                .profilePhoto(photoBytes)
                .build();
        when(imageService.store(photoBytes)).thenReturn(new Image(99L, photoBytes, ImageFormat.PNG));

        service.updateProfile(USER_ID, withPhoto);

        assertEquals(99L, fakeDao.profile.getProfileImageId());
    }

    @Test
    void updateProfileFallaSiNoHayUnPerfilPublicadoConEseId() {
        final InMemoryTutorDao fakeDao = new InMemoryTutorDao();
        final TutorServiceImpl service = serviceWithFakeDao(fakeDao);

        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> service.updateProfile(USER_ID, publication()));
        assertEquals(USER_ID, thrown.getTutorId());
    }

    @Test
    void updateProfileFallaSiElBarrioElegidoNoEstaEnElCatalogo() {
        final InMemoryTutorDao fakeDao = daoWithExistingProfile(null);
        final TutorServiceImpl service = serviceWithFakeDao(fakeDao);
        when(neighborhoodService.findById(999)).thenReturn(Optional.empty());

        final NeighborhoodNotFoundException thrown = assertThrows(NeighborhoodNotFoundException.class,
                () -> service.updateProfile(USER_ID, presencialPublication(999L)));
        assertEquals(999, thrown.getNeighborhoodId());
    }
}
