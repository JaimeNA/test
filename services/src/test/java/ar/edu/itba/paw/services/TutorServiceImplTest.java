package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.Image;
import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.NotificationPreferences;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.dto.RatingSummaryDTO;
import ar.edu.itba.paw.model.dto.SavedDTO;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorPublicationDTO;
import ar.edu.itba.paw.model.dto.TutorPreferencesDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.CertificateChangedException;
import ar.edu.itba.paw.model.exceptions.CertificateLanguageNotOfferedException;
import ar.edu.itba.paw.model.exceptions.CertificateNotFoundException;
import ar.edu.itba.paw.model.exceptions.DuplicateTutorLanguageException;
import ar.edu.itba.paw.model.exceptions.FavoriteAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.FavoriteNotFoundException;
import ar.edu.itba.paw.model.exceptions.InvalidAdvanceDaysException;
import ar.edu.itba.paw.model.exceptions.SelfFavoriteException;
import ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException;
import ar.edu.itba.paw.model.exceptions.TooManyCategoriesException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotFoundException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.persistence.TutorDao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/**
 * "What the service handed to the DAO" is observed by stubbing the DAO on
 * the exact argument that matters (eq(...) / isNull()) and returning a
 * distinguishable value: under STRICT_STUBS, a call with any other argument
 * does not match, the DAO returns null and the assert on the return value
 * fails.
 */
@ExtendWith(MockitoExtension.class)
class TutorServiceImplTest {

    private static final long USER_ID = 42L;
    private static final String EMAIL = "ana@mail.com";
    private static final String NAME = "Ana Pérez";
    private static final long PHOTO_ID = 42L;
    private static final long UNKNOWN_NEIGHBORHOOD_ID = 999L;
    private static final Neighborhood PALERMO = new Neighborhood(22, "Palermo");

    @Mock
    private TutorDao tutorDao;

    @Mock
    private UserService userService;

    @Mock
    private NeighborhoodService neighborhoodService;

    @Mock
    private LanguageNameMatcher languageNameMatcher;

    @Mock
    private ReviewService reviewService;

    @Mock
    private CertificateService certificateService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private TutorServiceImpl tutorService;

    private static TutorPublicationDTO.Builder basePublication() {
        return TutorPublicationDTO.builder()
                .presentation("Clases de conversación.")
                .modalities(EnumSet.of(Modality.VIRTUAL))
                .hourlyRate(new BigDecimal("7000"))
                .languages(Collections.singletonList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1)))
                .availability(Collections.singletonList(
                    new WeeklyTimeRange((short) 0, LocalTime.of(8, 0), LocalTime.of(9, 0))));
    }

    private static TutorPublicationDTO publication() {
        return basePublication().build();
    }

    private static TutorPublicationDTO publicationWithPhoto(final FileContentDTO photo) {
        return basePublication().profilePhoto(photo).build();
    }

    private static TutorPublicationDTO presencialPublication(final long neighborhoodId) {
        return basePublication().modalities(EnumSet.of(Modality.PRESENCIAL)).neighborhoodId(neighborhoodId).build();
    }

    private static User user() {
        return new User(USER_ID, EMAIL, null, NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE, OffsetDateTime.now(), true);
    }

    private static User userWithPhoto() {
        return new User(USER_ID, EMAIL, null, NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE, OffsetDateTime.now(),
                new Image(PHOTO_ID, new byte[] { 1 }, "image/png"), null, Set.of(), true,
                NotificationPreferences.allEnabled());
    }

    private static Tutor publishedTutor() {
        return Tutor.builder(USER_ID).published(true).build();
    }

    private static final long OTHER_USER_ID = 7L;

    private static Tutor pausedTutor() {
        return Tutor.builder(USER_ID).published(false).build();
    }

    private static final long CERTIFICATE_ID = 55L;
    private static final long OTHER_CERTIFICATE_ID = 56L;
    private static final FileContentDTO PDF = new FileContentDTO(new byte[] { 0x25, 0x50, 0x44, 0x46, 0x2D },
            "application/pdf");

    /** A published tutor teaching English, with that certificate (or none). */
    private static Tutor tutorTeachingEnglish(final Long certificateId) {
        return tutorTeachingEnglish(true, certificateId);
    }

    private static Tutor tutorTeachingEnglish(final boolean published, final Long certificateId) {
        final Tutor tutorRef = Tutor.builder(USER_ID).published(published).build();
        final Certificate certificate = certificateId == null ? null
                : new Certificate(certificateId, PDF.getBytes(), PDF.getContentType());
        final TutorLanguage english = new TutorLanguage(7L, tutorRef, Language.EN, ProficiencyLevel.B1,
                ProficiencyLevel.C1, new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY, certificate, false);
        return Tutor.builder(USER_ID).published(published).languages(Collections.singletonList(english)).build();
    }

    @Test
    void saveCreatingResolvesTheChosenNeighborhoodAndPassesItToTheDao() {
        // Arrange
        final Tutor created = publishedTutor();
        when(userService.assignRole(USER_ID, Role.TUTOR)).thenReturn(user());
        when(neighborhoodService.findById(PALERMO.getId())).thenReturn(Optional.of(PALERMO));
        when(tutorDao.createProfile(any(), any(), any(), anyBoolean(), anyShort(), any(), eq(PALERMO), anyInt(), anyInt()))
                .thenReturn(created);

        // Act
        final Tutor published = tutorService.save(USER_ID, presencialPublication(PALERMO.getId())).getValue();

        // Assert
        assertEquals(created, published);
    }

    @Test
    void saveCreatingThrowsWhenTheChosenNeighborhoodIsNotInTheCatalog() {
        // Arrange
        when(neighborhoodService.findById(UNKNOWN_NEIGHBORHOOD_ID)).thenReturn(Optional.empty());

        // Act
        final NeighborhoodNotFoundException thrown = assertThrows(NeighborhoodNotFoundException.class,
                () -> tutorService.save(USER_ID, presencialPublication(UNKNOWN_NEIGHBORHOOD_ID)));

        // Assert
        assertEquals(UNKNOWN_NEIGHBORHOOD_ID, thrown.getNeighborhoodId());
    }

    /**
     * One photo per user: the upload goes to the account, and the profile is
     * created for the user as they read after that (the one carrying the photo),
     * not for the pre-upload snapshot. userService.updateProfilePhoto is stubbed
     * on the exact photo: under STRICT_STUBS an unused stub fails the test.
     */
    @Test
    void saveCreatingStoresTheUploadedPhotoOnTheAccountAndCreatesTheProfileForTheUpdatedUser() {
        // Arrange
        final Tutor created = publishedTutor();
        final FileContentDTO photo = new FileContentDTO(new byte[] { 1, 2, 3 }, "image/png");
        final User updatedUser = userWithPhoto();
        when(userService.assignRole(USER_ID, Role.TUTOR)).thenReturn(user());
        when(userService.updateProfilePhoto(USER_ID, photo)).thenReturn(updatedUser);
        when(tutorDao.createProfile(same(updatedUser), any(), any(), anyBoolean(), anyShort(), any(), any(), anyInt(), anyInt()))
                .thenReturn(created);

        // Act
        final Tutor published = tutorService.save(USER_ID, publicationWithPhoto(photo)).getValue();

        // Assert
        assertEquals(created, published);
    }

    /**
     * No upload, no photo change: updateProfilePhoto is not stubbed, so a call
     * would return null and fail below.
     */
    @Test
    void saveCreatingLeavesTheAccountsPhotoAloneWhenNoneIsUploaded() {
        // Arrange
        final Tutor created = publishedTutor();
        final User user = userWithPhoto();
        when(userService.assignRole(USER_ID, Role.TUTOR)).thenReturn(user);
        when(tutorDao.createProfile(same(user), any(), any(), anyBoolean(), anyShort(), any(), any(), anyInt(), anyInt()))
                .thenReturn(created);

        // Act
        final Tutor published = tutorService.save(USER_ID, publication()).getValue();

        // Assert
        assertEquals(created, published);
    }

    /**
     * A virtual-only tutor: the neighborhood id is never resolved (findById is not
     * stubbed).
     */
    @Test
    void saveCreatingIgnoresTheNeighborhoodForAVirtualOnlyTutor() {
        // Arrange
        final Tutor created = publishedTutor();
        when(userService.assignRole(USER_ID, Role.TUTOR)).thenReturn(user());
        when(tutorDao.createProfile(any(), any(), any(), anyBoolean(), anyShort(), any(), isNull(), anyInt(), anyInt()))
                .thenReturn(created);

        // Act
        final Tutor published = tutorService.save(USER_ID,
                basePublication().neighborhoodId(PALERMO.getId()).build()).getValue();

        // Assert
        assertEquals(created, published);
    }

    @Test
    void saveCreatingThrowsWhenTheUserDoesNotExist() {
        // Arrange
        when(userService.assignRole(USER_ID, Role.TUTOR)).thenThrow(new UserNotFoundException(USER_ID));

        // Act
        final UserNotFoundException thrown = assertThrows(UserNotFoundException.class,
                () -> tutorService.save(USER_ID, publication()));

        // Assert
        assertEquals(USER_ID, thrown.getUserId().longValue());
    }

    /**
     * A new profile is a draft: createProfile is stubbed only for
     * published = false, so creating it published would not get the profile back.
     */
    @Test
    void saveCreatesADraftWhenTheUserHasNoProfile() {
        // Arrange
        final Tutor created = pausedTutor();
        when(userService.assignRole(USER_ID, Role.TUTOR)).thenReturn(user());
        when(tutorDao.createProfile(any(), any(), any(), eq(false), anyShort(), any(), any(), anyInt(), anyInt()))
                .thenReturn(created);

        // Act
        final SavedDTO<Tutor> saved = tutorService.save(USER_ID, publication());

        // Assert
        assertTrue(saved.isCreated());
        assertEquals(created, saved.getValue());
    }

    /**
     * Regression of the old publish: tutor_profiles.tutor_id is the user's own
     * id (no surrogate), so saving again must replace the profile, paused or
     * not, instead of reaching the primary key. assignRole is not stubbed: a
     * replaced profile grants no role.
     */
    @Test
    void saveReplacesThePausedProfileTheUserAlreadyHas() {
        // Arrange
        final Tutor paused = pausedTutor();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(paused));

        // Act
        final SavedDTO<Tutor> saved = tutorService.save(USER_ID, publication());

        // Assert
        assertFalse(saved.isCreated());
        assertEquals(paused, saved.getValue());
    }

    /**
     * Regression: tutor_languages has a UNIQUE (tutor_id, language_code)
     * constraint, so a publication listing the same language twice used to
     * reach the DAO and crash with a DuplicateKeyException instead of a
     * domain error the webapp can map. userService is never stubbed: the
     * check runs before assignRole, so no role is ever assigned.
     */
    @Test
    void saveCreatingThrowsWhenALanguageIsRepeated() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.empty());
        final TutorPublicationDTO repeated = basePublication()
                .languages(Arrays.asList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1),
                        new LanguageOffer(Language.EN, ProficiencyLevel.A1, ProficiencyLevel.A2)))
                .build();

        // Act
        final DuplicateTutorLanguageException thrown = assertThrows(DuplicateTutorLanguageException.class,
                () -> tutorService.save(USER_ID, repeated));

        // Assert
        assertEquals(Language.EN, thrown.getLanguage());
    }

    /**
     * The created profile's user carries the account's full role set, TUTOR included.
     */
    @Test
    void saveCreatingReturnsATutorWhoseUserHoldsTheTutorRole() {
        // Arrange
        final User withTutorRole = new User(USER_ID, EMAIL, null, NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE,
                OffsetDateTime.now(), null, null, Set.of(Role.STUDENT, Role.TUTOR), true, NotificationPreferences.allEnabled());
        final Tutor created = Tutor.builder(USER_ID).published(true).user(withTutorRole).build();
        when(userService.assignRole(USER_ID, Role.TUTOR)).thenReturn(withTutorRole);
        when(tutorDao.createProfile(same(withTutorRole), any(), any(), anyBoolean(), anyShort(), any(), any(), anyInt(), anyInt()))
                .thenReturn(created);

        // Act
        final Tutor published = tutorService.save(USER_ID, publication()).getValue();

        // Assert
        assertEquals(Set.of(Role.STUDENT, Role.TUTOR), published.getUser().getRoles());
    }

    @Test
    void searchReturnsTheRequestedPageWithTheTotalCount() {
        // Arrange
        final TutorSearchCriteriaDTO criteria = TutorSearchCriteriaDTO.builder().page(2).pageSize(2).build();
        when(tutorDao.search(criteria)).thenReturn(new PageDTO<>(matchesOf(1L, 2L), 2, 2, 5));

        // Act
        final PageDTO<TutorMatchDTO> page = tutorService.search(criteria);

        // Assert
        assertEquals(List.of(1L, 2L), tutorIdsOf(page));
        assertEquals(5, page.getTotalItems());
        assertEquals(3, page.getTotalPages());
        assertEquals(2, page.getPage());
        assertTrue(page.isHasNext());
        assertTrue(page.isHasPrevious());
    }

    @Test
    void searchComposesRatingSummariesForEveryTutorInThePage() {
        // Arrange
        final TutorSearchCriteriaDTO criteria = TutorSearchCriteriaDTO.builder().build();
        final RatingSummaryDTO summaryA = new RatingSummaryDTO(new BigDecimal("4.5"), 8);
        when(tutorDao.search(criteria)).thenReturn(
                new PageDTO<>(matchesOf(1L, 2L), criteria.getPage(), criteria.getPageSize(), 2));
        when(reviewService.getSummaries(eq(List.of(1L, 2L)))).thenReturn(Map.of(1L, summaryA));

        // Act
        final PageDTO<TutorMatchDTO> page = tutorService.search(criteria);

        // Assert
        final Map<Long, RatingSummaryDTO> byId = page.getItems().stream()
                .collect(Collectors.toMap(match -> match.getTutor().getId(), TutorMatchDTO::getRating));
        assertEquals(summaryA, byId.get(1L));
        assertEquals(RatingSummaryDTO.EMPTY, byId.get(2L));
    }

    @Test
    void searchByAffinityKeepsEachTutorsAffinityAlongWithTheRating() {
        // Arrange
        final TutorSearchCriteriaDTO criteria = TutorSearchCriteriaDTO.builder()
                .language(Language.EN)
                .sortField(TutorSortField.AFFINITY)
                .preferences(TutorPreferencesDTO.builder().modality(Modality.VIRTUAL).build())
                .build();
        final RatingSummaryDTO summary = new RatingSummaryDTO(new BigDecimal("4.5"), 8);
        when(tutorDao.search(criteria)).thenReturn(new PageDTO<>(
                List.of(new TutorMatchDTO(Tutor.builder(1L).build(), 66)), criteria.getPage(), criteria.getPageSize(), 1));
        when(reviewService.getSummaries(eq(List.of(1L)))).thenReturn(Map.of(1L, summary));

        // Act
        final PageDTO<TutorMatchDTO> page = tutorService.search(criteria);

        // Assert
        assertEquals(66, page.getItems().get(0).getAffinityPercent());
        assertEquals(summary, page.getItems().get(0).getRating());
    }

    @Test
    void searchSuggestedForAStudentReplacesTheChosenLanguageFiltersWithTheirLanguages() {
        // Arrange
        final List<StudentLanguage> studying = List.of(new StudentLanguage(Language.EN, ProficiencyLevel.B1, null));
        final TutorSearchCriteriaDTO criteria = TutorSearchCriteriaDTO.builder()
                .language(Language.DE)
                .minLevel(ProficiencyLevel.C1)
                .suggestedForUserId(USER_ID)
                .build();
        when(userService.getLanguages(USER_ID)).thenReturn(studying);
        when(tutorDao.search(argThat(c -> c.getLanguage() == null && c.getMinLevel() == null
                && c.getStudentLanguages().equals(studying))))
                .thenReturn(new PageDTO<>(matchesOf(1L), criteria.getPage(), criteria.getPageSize(), 1));

        // Act
        final PageDTO<TutorMatchDTO> page = tutorService.search(criteria);

        // Assert
        assertEquals(List.of(1L), tutorIdsOf(page));
    }

    @Test
    void searchSuggestedForAStudentWithoutLanguagesKeepsTheChosenFilters() {
        // Arrange
        final TutorSearchCriteriaDTO criteria = TutorSearchCriteriaDTO.builder()
                .language(Language.DE)
                .suggestedForUserId(USER_ID)
                .build();
        when(userService.getLanguages(USER_ID)).thenReturn(Collections.emptyList());
        when(tutorDao.search(criteria)).thenReturn(
                new PageDTO<>(matchesOf(1L), criteria.getPage(), criteria.getPageSize(), 1));

        // Act
        final PageDTO<TutorMatchDTO> page = tutorService.search(criteria);

        // Assert
        assertEquals(List.of(1L), tutorIdsOf(page));
    }

    private static List<TutorMatchDTO> matchesOf(final Long... tutorIds) {
        return Arrays.stream(tutorIds)
                .map(id -> new TutorMatchDTO(Tutor.builder(id).build(), null))
                .collect(Collectors.toList());
    }

    private static List<Long> tutorIdsOf(final PageDTO<TutorMatchDTO> page) {
        return page.getItems().stream().map(match -> match.getTutor().getId()).collect(Collectors.toList());
    }

    @Test
    void getPublishedByIdReturnsThePublishedProfile() {
        // Arrange
        final Tutor tutor = publishedTutor();
        when(tutorDao.findPublishedById(USER_ID)).thenReturn(Optional.of(tutor));

        // Act
        final Tutor found = tutorService.getPublishedById(USER_ID);

        // Assert
        assertEquals(tutor, found);
    }

    @Test
    void getPublishedByIdThrowsWhenThereIsNoPublishedTutorWithThatId() {
        // Arrange
        when(tutorDao.findPublishedById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.getPublishedById(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    @Test
    void getPublishedByIdForBookingReturnsThePublishedProfile() {
        // Arrange
        final Tutor tutor = publishedTutor();
        when(tutorDao.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(tutor));

        // Act
        final Tutor found = tutorService.getPublishedByIdForBooking(USER_ID);

        // Assert
        assertEquals(tutor, found);
    }

    @Test
    void getPublishedByIdForBookingThrowsWhenTheTutorDoesNotExist() {
        // Arrange
        when(tutorDao.findByIdForUpdate(USER_ID)).thenReturn(Optional.empty());

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.getPublishedByIdForBooking(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    @Test
    void getPublishedByIdForBookingThrowsWhenThePublicationIsPaused() {
        // Arrange
        when(tutorDao.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(pausedTutor()));

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.getPublishedByIdForBooking(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    // ---- paused publication ----------------------------------------------

    @Test
    void getByIdReturnsAPausedProfile() {
        // Arrange
        final Tutor paused = pausedTutor();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(paused));

        // Act
        final Tutor found = tutorService.getById(USER_ID);

        // Assert
        assertEquals(paused, found);
        assertFalse(found.isPublished());
    }

    @Test
    void getByIdThrowsWhenThereIsNoProfileWithThatId() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.getById(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    @Test
    void deleteThrowsWhenThereIsNoProfileWithThatId() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.delete(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    private static User viewer(final long id, final boolean enabled, final Role... roles) {
        return new User(id, EMAIL, null, NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE, OffsetDateTime.now(),
                null, null, roles.length == 0 ? EnumSet.noneOf(Role.class) : EnumSet.copyOf(Arrays.asList(roles)),
                enabled, NotificationPreferences.allEnabled());
    }

    private static Stream<Arguments> visibleCases() {
        return Stream.of(
                Arguments.of(true, null),
                Arguments.of(true, viewer(OTHER_USER_ID, true)),
                Arguments.of(false, viewer(USER_ID, true, Role.TUTOR)),
                Arguments.of(false, viewer(OTHER_USER_ID, true, Role.ADMIN)));
    }

    private static Stream<Arguments> hiddenCases() {
        return Stream.of(
                Arguments.of((Object) null),
                Arguments.of(viewer(OTHER_USER_ID, true, Role.STUDENT)),
                Arguments.of(viewer(OTHER_USER_ID, false, Role.ADMIN)));
    }

    @ParameterizedTest
    @MethodSource("visibleCases")
    void getVisibleByIdReturnsTheProfileWhenTheViewerMaySeeIt(final boolean published, final User viewer) {
        // Arrange
        final Tutor tutor = Tutor.builder(USER_ID).published(published).build();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(tutor));

        // Act
        final Tutor found = tutorService.getVisibleById(USER_ID, viewer);

        // Assert
        assertEquals(tutor, found);
    }

    @ParameterizedTest
    @MethodSource("hiddenCases")
    void getVisibleByIdHidesAPausedProfileFromWhoeverMayNotSeeIt(final User viewer) {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(pausedTutor()));

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.getVisibleById(USER_ID, viewer));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    private static final long LANGUAGE_ROW_ID = 7L;
    private static final long REVIEWED_CERTIFICATE_ID = 5L;

    private static TutorLanguage englishWithCertificate(final Long certificateId) {
        final Certificate certificate = certificateId == null ? null
                : new Certificate(certificateId, PDF.getBytes(), PDF.getContentType());
        return new TutorLanguage(LANGUAGE_ROW_ID, publishedTutor(), Language.EN, ProficiencyLevel.B1,
                ProficiencyLevel.C1, new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY, certificate, false);
    }

    private void review(final boolean verify, final long reviewedCertificateId) {
        if (verify) {
            tutorService.verifyCertificate(LANGUAGE_ROW_ID, reviewedCertificateId);
        } else {
            tutorService.rejectCertificate(LANGUAGE_ROW_ID, reviewedCertificateId);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void certificateReviewThrowsWhenLanguageHasNoCertificate(final boolean verify) {
        // Arrange
        final TutorLanguage language = englishWithCertificate(null);
        when(tutorDao.findLanguageByIdForUpdate(LANGUAGE_ROW_ID)).thenReturn(Optional.of(language));

        // Act
        final CertificateNotFoundException thrown = assertThrows(CertificateNotFoundException.class,
                () -> review(verify, REVIEWED_CERTIFICATE_ID));

        // Assert
        assertEquals(REVIEWED_CERTIFICATE_ID, thrown.getCertificateId());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void certificateReviewThrowsWhenCertificateWasReplaced(final boolean verify) {
        // Arrange
        final TutorLanguage language = englishWithCertificate(9L);
        when(tutorDao.findLanguageByIdForUpdate(LANGUAGE_ROW_ID)).thenReturn(Optional.of(language));

        // Act
        final CertificateChangedException thrown = assertThrows(CertificateChangedException.class,
                () -> review(verify, REVIEWED_CERTIFICATE_ID));

        // Assert
        assertEquals(LANGUAGE_ROW_ID, thrown.getTutorLanguageId());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void certificateReviewThrowsWhenLanguageIsGone(final boolean verify) {
        // Arrange
        when(tutorDao.findLanguageByIdForUpdate(LANGUAGE_ROW_ID)).thenReturn(Optional.empty());

        // Act
        final TutorLanguageNotFoundException thrown = assertThrows(TutorLanguageNotFoundException.class,
                () -> review(verify, REVIEWED_CERTIFICATE_ID));

        // Assert
        assertEquals(LANGUAGE_ROW_ID, thrown.getTutorLanguageId());
    }

    @Test
    void pausePublicationThrowsWhenThereIsNoProfileWithThatId() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.pausePublication(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    @Test
    void resumePublicationThrowsWhenThereIsNoProfileWithThatId() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.resumePublication(USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    /** Editing does not depend on being visible: a paused tutor still edits their profile. */
    @Test
    void saveReplacingUpdatesAPausedProfile() {
        // Arrange
        final Tutor paused = pausedTutor();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(paused));

        // Act
        final Tutor updated = tutorService.save(USER_ID, publication()).getValue();

        // Assert
        assertEquals(paused, updated);
        assertFalse(updated.isPublished());
    }

    @Test
    void saveReplacingReturnsTheReloadedProfile() {
        // Arrange
        final Tutor existing = publishedTutor();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(existing));

        // Act
        final Tutor updated = tutorService.save(USER_ID, publication()).getValue();

        // Assert
        assertEquals(existing, updated);
    }

    /**
     * The new photo lands on the account, not on the tutor row.
     * userService.updateProfilePhoto is stubbed on the exact photo: under
     * STRICT_STUBS an unused stub fails the test.
     */
    @Test
    void saveReplacingStoresTheNewPhotoOnTheAccountWhenOneIsGiven() {
        // Arrange
        final Tutor existing = publishedTutor();
        final FileContentDTO photo = new FileContentDTO(new byte[] { 1, 2, 3 }, "image/png");
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(existing));
        when(userService.updateProfilePhoto(USER_ID, photo)).thenReturn(userWithPhoto());

        // Act
        final Tutor updated = tutorService.save(USER_ID, publicationWithPhoto(photo)).getValue();

        // Assert
        assertEquals(existing, updated);
    }

    @Test
    void saveReplacingThrowsWhenTheChosenNeighborhoodIsNotInTheCatalog() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(publishedTutor()));
        when(neighborhoodService.findById(UNKNOWN_NEIGHBORHOOD_ID)).thenReturn(Optional.empty());

        // Act
        final NeighborhoodNotFoundException thrown = assertThrows(NeighborhoodNotFoundException.class,
                () -> tutorService.save(USER_ID, presencialPublication(UNKNOWN_NEIGHBORHOOD_ID)));

        // Assert
        assertEquals(UNKNOWN_NEIGHBORHOOD_ID, thrown.getNeighborhoodId());
    }

    /**
     * Same regression as saveCreatingThrowsWhenALanguageIsRepeated, for a replaced profile.
     */
    @Test
    void saveReplacingThrowsWhenALanguageIsRepeated() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(publishedTutor()));
        final TutorPublicationDTO repeated = basePublication()
                .languages(Arrays.asList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1),
                        new LanguageOffer(Language.EN, ProficiencyLevel.A1, ProficiencyLevel.A2)))
                .build();

        // Act
        final DuplicateTutorLanguageException thrown = assertThrows(DuplicateTutorLanguageException.class,
                () -> tutorService.save(USER_ID, repeated));

        // Assert
        assertEquals(Language.EN, thrown.getLanguage());
    }

    // ---- categories --------------------------------------------------------

    private static Set<TutorCategory> firstCategories(final int howMany) {
        return Arrays.stream(TutorCategory.values())
                .limit(howMany)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(TutorCategory.class)));
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 1, TutorCategory.MAX_PER_TUTOR })
    void saveCreatingAcceptsUpToTheMaximumNumberOfCategories(final int chosen) {
        // Arrange
        final Tutor created = publishedTutor();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.empty());
        when(userService.assignRole(USER_ID, Role.TUTOR)).thenReturn(user());
        when(tutorDao.createProfile(any(), any(), any(), anyBoolean(), anyShort(), any(), any(), anyInt(), anyInt()))
                .thenReturn(created);
        final TutorPublicationDTO publication = basePublication().categories(firstCategories(chosen)).build();

        // Act
        final Tutor published = tutorService.save(USER_ID, publication).getValue();

        // Assert
        assertEquals(created, published);
    }

    @ParameterizedTest
    @ValueSource(ints = { TutorCategory.MAX_PER_TUTOR + 1, 15 })
    void saveCreatingThrowsWhenMoreThanTheMaximumCategoriesAreChosen(final int chosen) {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.empty());
        final TutorPublicationDTO tooMany = basePublication().categories(firstCategories(chosen)).build();

        // Act
        final TooManyCategoriesException thrown = assertThrows(TooManyCategoriesException.class,
                () -> tutorService.save(USER_ID, tooMany));

        // Assert
        assertEquals(chosen, thrown.getChosen());
        assertEquals(TutorCategory.MAX_PER_TUTOR, thrown.getMax());
    }

    /** Same regression as publishThrowsWhenMoreThanTheMaximumCategoriesAreChosen, for the edit path. */
    @ParameterizedTest
    @ValueSource(ints = { TutorCategory.MAX_PER_TUTOR + 1, 15 })
    void saveReplacingThrowsWhenMoreThanTheMaximumCategoriesAreChosen(final int chosen) {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(publishedTutor()));
        final TutorPublicationDTO tooMany = basePublication().categories(firstCategories(chosen)).build();

        // Act
        final TooManyCategoriesException thrown = assertThrows(TooManyCategoriesException.class,
                () -> tutorService.save(USER_ID, tooMany));

        // Assert
        assertEquals(chosen, thrown.getChosen());
        assertEquals(TutorCategory.MAX_PER_TUTOR, thrown.getMax());
    }

    // ---- certificates ---------------------------------------------------

    @Test
    void saveCreatingThrowsWhenACertificateComesForALanguageThePublicationDoesNotOffer() {
        // Arrange
        final TutorPublicationDTO publication = basePublication()
                .certificates(Map.of(Language.FR, PDF))
                .build();

        // Act
        final CertificateLanguageNotOfferedException thrown = assertThrows(
                CertificateLanguageNotOfferedException.class, () -> tutorService.save(USER_ID, publication));

        // Assert
        assertEquals(Language.FR, thrown.getLanguage());
    }

    /** The tutor taught French before, but this publication drops it: no certificate can land on it. */
    @Test
    void saveReplacingThrowsWhenACertificateComesForALanguageThePublicationDoesNotOffer() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(tutorTeachingEnglish(null)));
        final TutorPublicationDTO publication = basePublication()
                .certificates(Map.of(Language.FR, PDF))
                .build();

        // Act
        final CertificateLanguageNotOfferedException thrown = assertThrows(
                CertificateLanguageNotOfferedException.class,
                () -> tutorService.save(USER_ID, publication));

        // Assert
        assertEquals(Language.FR, thrown.getLanguage());
    }

    @Test
    void saveCreatingThrowsWhenMinAdvanceDaysIsLessThanOne() {
        // Arrange
        final TutorPublicationDTO publication = basePublication().minAdvanceDays(0).build();

        // Act
        final InvalidAdvanceDaysException thrown = assertThrows(InvalidAdvanceDaysException.class,
                () -> tutorService.save(USER_ID, publication));

        // Assert
        assertEquals(0, thrown.getMinAdvanceDays());
        assertEquals(30, thrown.getMaxAdvanceDays());
    }

    @Test
    void saveCreatingThrowsWhenMinAdvanceDaysIsGreaterThanThirty() {
        // Arrange
        final TutorPublicationDTO publication = basePublication().minAdvanceDays(31).maxAdvanceDays(40).build();

        // Act
        final InvalidAdvanceDaysException thrown = assertThrows(InvalidAdvanceDaysException.class,
                () -> tutorService.save(USER_ID, publication));

        // Assert
        assertEquals(31, thrown.getMinAdvanceDays());
        assertEquals(40, thrown.getMaxAdvanceDays());
    }

    @Test
    void saveCreatingThrowsWhenMaxAdvanceDaysIsGreaterThanThreeHundredSixtyFive() {
        // Arrange
        final TutorPublicationDTO publication = basePublication().minAdvanceDays(1).maxAdvanceDays(366).build();

        // Act
        final InvalidAdvanceDaysException thrown = assertThrows(InvalidAdvanceDaysException.class,
                () -> tutorService.save(USER_ID, publication));

        // Assert
        assertEquals(1, thrown.getMinAdvanceDays());
        assertEquals(366, thrown.getMaxAdvanceDays());
    }

    @Test
    void saveCreatingThrowsWhenMinAdvanceDaysIsGreaterThanMaxAdvanceDays() {
        // Arrange
        final TutorPublicationDTO publication = basePublication().minAdvanceDays(20).maxAdvanceDays(10).build();

        // Act
        final InvalidAdvanceDaysException thrown = assertThrows(InvalidAdvanceDaysException.class,
                () -> tutorService.save(USER_ID, publication));

        // Assert
        assertEquals(20, thrown.getMinAdvanceDays());
        assertEquals(10, thrown.getMaxAdvanceDays());
    }

    @Test
    void saveReplacingThrowsWhenMinAdvanceDaysIsGreaterThanMaxAdvanceDays() {
        // Arrange
        final Tutor current = publishedTutor();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(current));
        final TutorPublicationDTO publication = basePublication().minAdvanceDays(25).maxAdvanceDays(15).build();

        // Act
        final InvalidAdvanceDaysException thrown = assertThrows(InvalidAdvanceDaysException.class,
                () -> tutorService.save(USER_ID, publication));

        // Assert
        assertEquals(25, thrown.getMinAdvanceDays());
        assertEquals(15, thrown.getMaxAdvanceDays());
    }

    private static TutorLanguage englishOf(final Tutor tutor) {
        return tutor.findLanguage(Language.EN).orElseThrow(IllegalStateException::new);
    }

    @Test
    void uploadCertificateReturnsTheStoredCertificate() {
        // Arrange
        final Tutor tutor = tutorTeachingEnglish(CERTIFICATE_ID);
        final Certificate stored = new Certificate(OTHER_CERTIFICATE_ID, PDF.getBytes(), PDF.getContentType());
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(tutor));
        when(tutorDao.findLanguageByIdForUpdate(englishOf(tutor).getId())).thenReturn(Optional.of(englishOf(tutor)));
        when(certificateService.store(PDF)).thenReturn(stored);

        // Act
        final Certificate uploaded = tutorService.uploadCertificate(USER_ID, Language.EN, PDF);

        // Assert
        assertEquals(stored, uploaded);
    }

    @Test
    void uploadCertificateThrowsWhenTheTutorDoesNotOfferThatLanguage() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(tutorTeachingEnglish(null)));

        // Act
        final CertificateLanguageNotOfferedException thrown = assertThrows(CertificateLanguageNotOfferedException.class,
                () -> tutorService.uploadCertificate(USER_ID, Language.FR, PDF));

        // Assert
        assertEquals(Language.FR, thrown.getLanguage());
    }

    @Test
    void uploadCertificateThrowsWhenThereIsNoProfileWithThatId() {
        // Arrange
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.uploadCertificate(USER_ID, Language.EN, PDF));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    @Test
    void getCertificateReturnsTheCertificateOfAPublishedTutor() {
        // Arrange
        final Tutor tutor = tutorTeachingEnglish(CERTIFICATE_ID);
        final Certificate certificate = new Certificate(CERTIFICATE_ID, PDF.getBytes(), PDF.getContentType());
        when(tutorDao.findLanguageByCertificateId(CERTIFICATE_ID)).thenReturn(Optional.of(englishOf(tutor)));
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(tutor));
        when(certificateService.findById(CERTIFICATE_ID)).thenReturn(Optional.of(certificate));

        // Act
        final Certificate found = tutorService.getCertificate(CERTIFICATE_ID, null);

        // Assert
        assertEquals(certificate, found);
    }

    /** A paused tutor still opens their own certificates from the profile form. */
    @Test
    void getCertificateReturnsAPausedTutorsCertificateToThatTutor() {
        // Arrange
        final Tutor paused = tutorTeachingEnglish(false, CERTIFICATE_ID);
        final Certificate certificate = new Certificate(CERTIFICATE_ID, PDF.getBytes(), PDF.getContentType());
        when(tutorDao.findLanguageByCertificateId(CERTIFICATE_ID)).thenReturn(Optional.of(englishOf(paused)));
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(paused));
        when(certificateService.findById(CERTIFICATE_ID)).thenReturn(Optional.of(certificate));

        // Act
        final Certificate found = tutorService.getCertificate(CERTIFICATE_ID, viewer(USER_ID, true));

        // Assert
        assertEquals(certificate, found);
    }

    @Test
    void getCertificateHidesAPausedTutorsCertificateFromAnotherUser() {
        // Arrange
        final Tutor paused = tutorTeachingEnglish(false, CERTIFICATE_ID);
        when(tutorDao.findLanguageByCertificateId(CERTIFICATE_ID)).thenReturn(Optional.of(englishOf(paused)));
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(paused));

        // Act
        final TutorNotFoundException thrown = assertThrows(TutorNotFoundException.class,
                () -> tutorService.getCertificate(CERTIFICATE_ID, viewer(OTHER_USER_ID, true)));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    @Test
    void getCertificateThrowsWhenNoLanguageHoldsIt() {
        // Arrange
        when(tutorDao.findLanguageByCertificateId(CERTIFICATE_ID)).thenReturn(Optional.empty());

        // Act
        final CertificateNotFoundException thrown = assertThrows(CertificateNotFoundException.class,
                () -> tutorService.getCertificate(CERTIFICATE_ID, null));

        // Assert
        assertEquals(CERTIFICATE_ID, thrown.getCertificateId());
    }

    @Test
    void deleteCertificateThrowsWhenNoLanguageHoldsIt() {
        // Arrange
        when(tutorDao.findLanguageByCertificateId(CERTIFICATE_ID)).thenReturn(Optional.empty());

        // Act
        final CertificateNotFoundException thrown = assertThrows(CertificateNotFoundException.class,
                () -> tutorService.deleteCertificate(CERTIFICATE_ID, viewer(USER_ID, true)));

        // Assert
        assertEquals(CERTIFICATE_ID, thrown.getCertificateId());
    }

    /** The tutor replaced it between finding its language and locking it: the new one stays. */
    @Test
    void deleteCertificateThrowsWhenTheTutorReplacedItMeanwhile() {
        // Arrange
        final TutorLanguage found = englishOf(tutorTeachingEnglish(CERTIFICATE_ID));
        final TutorLanguage locked = englishOf(tutorTeachingEnglish(OTHER_CERTIFICATE_ID));
        when(tutorDao.findLanguageByCertificateId(CERTIFICATE_ID)).thenReturn(Optional.of(found));
        when(tutorDao.findLanguageByIdForUpdate(found.getId())).thenReturn(Optional.of(locked));

        // Act
        final CertificateChangedException thrown = assertThrows(CertificateChangedException.class,
                () -> tutorService.deleteCertificate(CERTIFICATE_ID, viewer(OTHER_USER_ID, true, Role.ADMIN)));

        // Assert
        assertEquals(found.getId(), thrown.getTutorLanguageId());
    }

    // ---- addFavorite -----------------------------------------------------

    @Test
    void addFavoriteOfTheStudentsOwnProfileThrowsSelfFavorite() {
        // Arrange
        final User student = user();
        final Tutor own = Tutor.builder(USER_ID).published(true).build();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(own));

        // Act
        final SelfFavoriteException thrown = assertThrows(SelfFavoriteException.class,
                () -> tutorService.addFavorite(student, USER_ID));

        // Assert
        assertEquals(USER_ID, thrown.getTutorId());
    }

    @Test
    void getFavoriteThrowsWhenTheStudentDidNotMarkTheTutor() {
        // Arrange
        final User student = user();
        final Tutor tutor = Tutor.builder(USER_ID + 1).published(true).build();
        when(tutorDao.findById(USER_ID + 1)).thenReturn(Optional.of(tutor));
        when(tutorDao.isFavorite(student, tutor)).thenReturn(false);

        // Act
        final FavoriteNotFoundException thrown = assertThrows(FavoriteNotFoundException.class,
                () -> tutorService.getFavorite(student, USER_ID + 1));

        // Assert
        assertEquals(USER_ID, thrown.getStudentId());
        assertEquals(USER_ID + 1, thrown.getTutorId());
    }

    @Test
    void addFavoriteTranslatesADuplicateKeyRaceIntoADomainException() {
        // Arrange
        final User student = user();
        final Tutor tutor = Tutor.builder(USER_ID + 1).published(true).build();
        when(tutorDao.findById(USER_ID)).thenReturn(Optional.of(tutor));
        doThrow(new DuplicateKeyException("duplicate")).when(tutorDao).addFavorite(student, tutor);

        // Act
        final FavoriteAlreadyExistsException thrown = assertThrows(FavoriteAlreadyExistsException.class,
                () -> tutorService.addFavorite(student, USER_ID));

        // Assert
        assertEquals(USER_ID + 1, thrown.getTutorId());
        assertEquals(USER_ID, thrown.getStudentId());
    }
}
