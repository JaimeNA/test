package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorCategory;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.TutorMatchDTO;
import ar.edu.itba.paw.model.dto.TutorPreferencesDTO;
import ar.edu.itba.paw.model.dto.TutorSearchCriteriaDTO;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises. Scenarios that need both
 * {@code search} and {@code count} are split into one test per method.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class TutorJpaDaoTest {

    private static final String EMAIL = "ana@example.com";
    private static final String NAME = "Ana Perez";
    private static final String CARLA_EMAIL = "carla@example.com";
    private static final String BRUNO_EMAIL = "bruno@example.com";
    private static final short MONDAY = 0;
    private static final short TUESDAY = 1;
    private static final short WEDNESDAY = 2;
    private static final short FRIDAY = 4;
    private static final OffsetDateTime JANUARY = OffsetDateTime.of(2026, 1, 1, 10, 0, 0, 0, ZoneOffset.UTC);
    private static final OffsetDateTime FEBRUARY = OffsetDateTime.of(2026, 2, 1, 10, 0, 0, 0, ZoneOffset.UTC);
    private static final OffsetDateTime MARCH = OffsetDateTime.of(2026, 3, 1, 10, 0, 0, 0, ZoneOffset.UTC);
    // Seeded by data.sql: id 5 is Belgrano, id 22 is Palermo.
    private static final Neighborhood BELGRANO = new Neighborhood(5, "Belgrano");
    private static final Neighborhood PALERMO = new Neighborhood(22, "Palermo");

    @Autowired
    private TutorJpaDao tutorDao;

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long tutorId;

    @BeforeEach
    void insertOwningUser() {
        tutorId = insertUser(EMAIL, NAME);
    }

    private User owner() {
        return new User(tutorId, EMAIL, null, NAME, null, AppLocale.ES, User.DEFAULT_TIMEZONE, OffsetDateTime.now(), true);
    }

    // ---- createProfile ---------------------------------------------------

    @Test
    void createProfileStoresTheProfileWithItsNeighborhood() {
        // Arrange
        final User owner = owner();

        // Act
        final Tutor tutor = tutorDao.createProfile(owner, "Headline", "My presentation", true,
                (short) 60, EnumSet.of(Modality.PRESENCIAL), BELGRANO, 3, 45);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT headline, presentation, published, minutes_per_class, min_advance_days, max_advance_days, neighborhood_id "
                        + "FROM tutor_profiles WHERE tutor_id = ?",
                tutorId);
        assertEquals(tutorId, tutor.getId());
        assertEquals("Headline", row.get("headline"));
        assertEquals("My presentation", row.get("presentation"));
        assertEquals(Boolean.TRUE, row.get("published"));
        assertEquals(60, ((Number) row.get("minutes_per_class")).intValue());
        assertEquals(3, ((Number) row.get("min_advance_days")).intValue());
        assertEquals(45, ((Number) row.get("max_advance_days")).intValue());
        assertEquals(3, tutor.getMinAdvanceDays());
        assertEquals(45, tutor.getMaxAdvanceDays());
        assertEquals(BELGRANO.getId(), ((Number) row.get("neighborhood_id")).longValue());
        assertEquals(BELGRANO, tutor.getNeighborhood());
    }

    @Test
    void createProfileStoresANullNeighborhoodForAVirtualTutor() {
        // Arrange
        final User owner = owner();

        // Act
        tutorDao.createProfile(owner, null, "My presentation", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL), null, 1, 30);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT neighborhood_id FROM tutor_profiles WHERE tutor_id = ?", tutorId);
        assertNull(row.get("neighborhood_id"));
    }

    @Test
    void createProfileInsertsEveryOfferedModality() {
        // Arrange
        final User owner = owner();

        // Act
        tutorDao.createProfile(owner, null, "My presentation", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL, Modality.PRESENCIAL), BELGRANO, 1, 30);

        // Assert
        em.flush();
        assertEquals(Arrays.asList("PRESENCIAL", "VIRTUAL"), storedModalities());
    }

    // ---- createLanguages / createAvailability ----------------------------

    @Test
    void createLanguagesInsertsEveryLanguage() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.createLanguages(tutor,
                Arrays.asList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1),
                        new LanguageOffer(Language.DE, ProficiencyLevel.A2, ProficiencyLevel.A1)),
                new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY);

        // Assert
        em.flush();
        final List<Map<String, Object>> rows = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT language_code, min_level, max_level, hourly_rate, currency "
                        + "FROM tutor_languages WHERE tutor_id = ? ORDER BY language_code",
                tutorId);
        assertEquals(2, rows.size());
        assertEquals("de", rows.get(0).get("language_code"));
        assertEquals("A1", rows.get(0).get("min_level"));
        assertEquals("A2", rows.get(0).get("max_level"));
        assertEquals("en", rows.get(1).get("language_code"));
        assertEquals("B1", rows.get(1).get("min_level"));
        assertEquals("C1", rows.get(1).get("max_level"));
        assertEquals(0, new BigDecimal("7000").compareTo((BigDecimal) rows.get(1).get("hourly_rate")));
        assertEquals(TutorLanguage.DEFAULT_CURRENCY, ((String) rows.get(1).get("currency")).trim());
    }

    @Test
    void createAvailabilityStoresOneRowPerRange() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.createAvailability(tutor, Collections.singletonList(
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 30))));

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT weekday, time_start, time_end FROM availability_rules WHERE tutor_id = ?", tutorId);
        assertEquals(MONDAY, ((Number) row.get("weekday")).shortValue());
        assertEquals(Time.valueOf(LocalTime.of(8, 0)), row.get("time_start"));
        assertEquals(Time.valueOf(LocalTime.of(9, 30)), row.get("time_end"));
    }

    // ---- updateProfile / updateLanguages / updateAvailability ------------

    @Test
    void updateProfileReplacesPresentationModalitiesAndNeighborhood() {
        // Arrange
        insertProfile(tutorId, "Old headline", "Old presentation", true, Modality.PRESENCIAL, BELGRANO.getId(),
                JANUARY);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateProfile(tutor, "New headline", "New presentation",
                EnumSet.of(Modality.VIRTUAL), PALERMO, 5, 60);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT headline, presentation, min_advance_days, max_advance_days, neighborhood_id FROM tutor_profiles WHERE tutor_id = ?", tutorId);
        assertEquals("New headline", row.get("headline"));
        assertEquals("New presentation", row.get("presentation"));
        assertEquals(5, ((Number) row.get("min_advance_days")).intValue());
        assertEquals(60, ((Number) row.get("max_advance_days")).intValue());
        assertEquals(PALERMO.getId(), ((Number) row.get("neighborhood_id")).longValue());
        assertEquals(Collections.singletonList("VIRTUAL"), storedModalities());
    }

    @Test
    void updateLanguagesReplacesTheOfferedLanguages() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(tutorId, "en", "A1", "C2", "7000");
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateLanguages(tutor, Collections.singletonList(
                new LanguageOffer(Language.DE, ProficiencyLevel.B1, ProficiencyLevel.B2)),
                new BigDecimal("9000"), TutorLanguage.DEFAULT_CURRENCY);

        // Assert
        em.flush();
        final List<String> codes = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT language_code FROM tutor_languages WHERE tutor_id = ?", String.class, tutorId);
        assertEquals(Collections.singletonList("de"), codes);
    }

    /**
     * Deleting and re-inserting a language the tutor keeps would violate
     * UNIQUE (tutor_id, language_code): the new row would be inserted before
     * the old one is deleted.
     */
    @Test
    void updateLanguagesUpdatesALanguageTheTutorKeeps() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(tutorId, "en", "A1", "C2", "7000");
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateLanguages(tutor, Arrays.asList(
                new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.B2),
                new LanguageOffer(Language.DE, ProficiencyLevel.A1, ProficiencyLevel.A2)),
                new BigDecimal("9000"), TutorLanguage.DEFAULT_CURRENCY);

        // Assert
        em.flush();
        final List<Map<String, Object>> rows = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT language_code, min_level, max_level, hourly_rate "
                        + "FROM tutor_languages WHERE tutor_id = ? ORDER BY language_code",
                tutorId);
        assertEquals(2, rows.size());
        assertEquals("de", rows.get(0).get("language_code"));
        assertEquals("en", rows.get(1).get("language_code"));
        assertEquals("B1", rows.get(1).get("min_level"));
        assertEquals("B2", rows.get(1).get("max_level"));
        assertEquals(0, new BigDecimal("9000").compareTo((BigDecimal) rows.get(1).get("hourly_rate")));
    }

    /**
     * The regression that matters for certificates: if offerLanguages ever
     * deleted and re-inserted a kept language, its certificate would be lost.
     */
    @Test
    void updateLanguagesKeepsTheCertificateOfALanguageTheTutorKeeps() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        final long certificateId = insertCertificate();
        insertLanguageWithCertificate(tutorId, "en", "A1", "C2", certificateId, true);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateLanguages(tutor, Collections.singletonList(
                new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C2)),
                new BigDecimal("9000"), TutorLanguage.DEFAULT_CURRENCY);

        // Assert
        em.flush();
        final Map<String, Object> row = languageRow(tutorId, "en");
        assertEquals(certificateId, ((Number) row.get("certificate_id")).longValue());
        assertEquals(Boolean.TRUE, row.get("certificate_verified"));
    }

    @Test
    void updateLanguagesUnverifiesTheCertificateWhenTheTopLevelChanges() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        final long certificateId = insertCertificate();
        insertLanguageWithCertificate(tutorId, "en", "A1", "B2", certificateId, true);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateLanguages(tutor, Collections.singletonList(
                new LanguageOffer(Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2)),
                new BigDecimal("9000"), TutorLanguage.DEFAULT_CURRENCY);

        // Assert
        em.flush();
        final Map<String, Object> row = languageRow(tutorId, "en");
        assertEquals(certificateId, ((Number) row.get("certificate_id")).longValue());
        assertEquals(Boolean.FALSE, row.get("certificate_verified"));
    }

    // ---- replaceCertificate / removeCertificate --------------------------

    @Test
    void replaceCertificateStoresTheNewOneUnverified() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        final long previous = insertCertificate();
        final long next = insertCertificate();
        final long tutorLanguageId = insertLanguageWithCertificate(tutorId, "en", "A1", "C2", previous, true);
        final TutorLanguage language = em.find(TutorLanguage.class, tutorLanguageId);
        final Certificate certificate = em.find(Certificate.class, next);

        // Act
        tutorDao.replaceCertificate(language, certificate);

        // Assert
        em.flush();
        final Map<String, Object> row = languageRow(tutorId, "en");
        assertEquals(next, ((Number) row.get("certificate_id")).longValue());
        assertEquals(Boolean.FALSE, row.get("certificate_verified"));
    }

    @Test
    void removeCertificateLeavesTheLanguageOfferedWithoutCertificate() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        final long certificateId = insertCertificate();
        final long tutorLanguageId = insertLanguageWithCertificate(tutorId, "en", "A1", "C2", certificateId, true);
        final TutorLanguage language = em.find(TutorLanguage.class, tutorLanguageId);

        // Act
        tutorDao.removeCertificate(language);

        // Assert
        em.flush();
        final Map<String, Object> row = languageRow(tutorId, "en");
        assertNull(row.get("certificate_id"));
        assertEquals(Boolean.FALSE, row.get("certificate_verified"));
    }

    // ---- createCategories / updateCategories ------------------------------

    @Test
    void createCategoriesInsertsEveryChosenCategory() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.createCategories(tutor, EnumSet.of(TutorCategory.LEGAL, TutorCategory.BUSINESS));

        // Assert
        em.flush();
        assertEquals(Arrays.asList("BUSINESS", "LEGAL"), storedCategories());
    }

    @Test
    void createCategoriesInsertsNothingForAnEmptySet() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.createCategories(tutor, EnumSet.noneOf(TutorCategory.class));

        // Assert
        em.flush();
        assertTrue(storedCategories().isEmpty());
    }

    @Test
    void updateCategoriesReplacesThePreviousSet() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertCategory(tutorId, TutorCategory.BUSINESS);
        insertCategory(tutorId, TutorCategory.LEGAL);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateCategories(tutor, EnumSet.of(TutorCategory.HEALTH));

        // Assert
        em.flush();
        assertEquals(Collections.singletonList("HEALTH"), storedCategories());
    }

    @Test
    void updateCategoriesWithAnEmptySetLeavesTheTutorWithNone() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertCategory(tutorId, TutorCategory.BUSINESS);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateCategories(tutor, EnumSet.noneOf(TutorCategory.class));

        // Assert
        em.flush();
        assertTrue(storedCategories().isEmpty());
    }

    @Test
    void findPublishedByIdReturnsTheTutorsCategories() {
        // Arrange
        final long id = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(id, TutorCategory.BUSINESS);
        insertCategory(id, TutorCategory.LEGAL);

        // Act
        final Optional<Tutor> found = tutorDao.findPublishedById(id);

        // Assert
        assertTrue(found.isPresent());
        assertEquals(EnumSet.of(TutorCategory.BUSINESS, TutorCategory.LEGAL), found.get().getCategories());
    }

    @Test
    void findPublishedByIdReturnsNoCategoriesForATutorWithNone() {
        // Arrange
        final long id = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");

        // Act
        final Optional<Tutor> found = tutorDao.findPublishedById(id);

        // Assert
        assertTrue(found.isPresent());
        assertTrue(found.get().getCategories().isEmpty());
    }

    /** The languages and the categories are two joins: their rows multiply and must not repeat a language. */
    @Test
    void findPublishedByIdKeepsEachLanguageOnceWhenTheTutorHasSeveralCategories() {
        // Arrange
        final long id = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertLanguage(id, "de", "A1", "A2", "8000");
        insertCategory(id, TutorCategory.BUSINESS);
        insertCategory(id, TutorCategory.LEGAL);
        insertCategory(id, TutorCategory.HEALTH);

        // Act
        final Optional<Tutor> found = tutorDao.findPublishedById(id);

        // Assert
        assertTrue(found.isPresent());
        assertEquals(2, found.get().getLanguages().size());
        assertEquals(3, found.get().getCategories().size());
    }

    @Test
    void searchReturnsEachTutorsOwnCategories() {
        // Arrange
        final long carla = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(carla, TutorCategory.BUSINESS);
        final long bruno = tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "en");
        insertCategory(bruno, TutorCategory.LEGAL);
        insertCategory(bruno, TutorCategory.HEALTH);

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().build());

        // Assert
        final Map<Long, Tutor> byId = tutorsOf(found).stream().collect(Collectors.toMap(Tutor::getId, tutor -> tutor));
        assertEquals(EnumSet.of(TutorCategory.BUSINESS), byId.get(carla).getCategories());
        assertEquals(EnumSet.of(TutorCategory.LEGAL, TutorCategory.HEALTH), byId.get(bruno).getCategories());
    }

    /** A LEFT JOIN, not a JOIN: a tutor with no categories must not vanish from the listing. */
    @Test
    void searchIncludesTutorsWithoutCategories() {
        // Arrange
        final long withCategory = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(withCategory, TutorCategory.BUSINESS);
        final long withoutCategory = tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().build());

        // Assert
        assertEquals(2, tutorsOf(found).size()
);
        assertTrue(idsOf(found).contains(withoutCategory));
    }

    // ---- category filter ---------------------------------------------------

    @ParameterizedTest
    @CsvSource({ "BUSINESS, 1", "LEGAL, 1", "BUSINESS;LEGAL, 2", "HEALTH, 0" })
    void searchFiltersByAnyOfTheChosenCategories(final String chosen, final int expected) {
        // Arrange
        insertBusinessLegalAndUncategorizedTutors();

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().categories(categoriesOf(chosen)).build());

        // Assert
        assertEquals(expected, tutorsOf(found).size()
);
    }

    @ParameterizedTest
    @CsvSource({ "BUSINESS, 1", "LEGAL, 1", "BUSINESS;LEGAL, 2", "HEALTH, 0" })
    void countFiltersByAnyOfTheChosenCategories(final String chosen, final int expected) {
        // Arrange
        insertBusinessLegalAndUncategorizedTutors();

        // Act
        final int count = tutorDao.count(criteria().categories(categoriesOf(chosen)).build());

        // Assert
        assertEquals(expected, count);
    }

    @Test
    void searchWithoutCategoriesDoesNotFilterByThem() {
        // Arrange
        insertBusinessLegalAndUncategorizedTutors();

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().categories(EnumSet.noneOf(TutorCategory.class)).build());

        // Assert
        assertEquals(3, tutorsOf(found).size()
);
    }

    /** Matching two of the chosen categories must not list the tutor twice. */
    @Test
    void searchListsATutorOnceWhenSeveralOfItsCategoriesMatch() {
        // Arrange
        final long id = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(id, TutorCategory.BUSINESS);
        insertCategory(id, TutorCategory.LEGAL);

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(
                criteria().categories(EnumSet.of(TutorCategory.BUSINESS, TutorCategory.LEGAL)).build());

        // Assert
        assertEquals(Collections.singletonList(id), idsOf(found));
    }

    @Test
    void countCountsATutorOnceWhenSeveralOfItsCategoriesMatch() {
        // Arrange
        final long id = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(id, TutorCategory.BUSINESS);
        insertCategory(id, TutorCategory.LEGAL);

        // Act
        final int count = tutorDao.count(
                criteria().categories(EnumSet.of(TutorCategory.BUSINESS, TutorCategory.LEGAL)).build());

        // Assert
        assertEquals(1, count);
    }

    @Test
    void searchCombinesTheCategoryFilterWithTheOthers() {
        // Arrange
        final long englishBusiness = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(englishBusiness, TutorCategory.BUSINESS);
        final long germanBusiness = tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "de");
        insertCategory(germanBusiness, TutorCategory.BUSINESS);

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria()
                .categories(EnumSet.of(TutorCategory.BUSINESS)).language(Language.DE).build());

        // Assert
        assertEquals(Collections.singletonList(germanBusiness), idsOf(found));
    }

    /**
     * Would throw a FK violation (ON DELETE RESTRICT from reservations) if
     * this replaced availability_rules with a DELETE instead of expiring the
     * old rows.
     */
    @Test
    void updateAvailabilityKeepsRowsReferencedByAnExistingReservation() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertAvailability(tutorId, MONDAY, "08:00:00", "09:30:00");
        final long oldAvailabilityId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT availability_id FROM availability_rules WHERE tutor_id = ?", Long.class, tutorId);
        final long studentId = insertUser("student-avail@example.com", "Student");
        final OffsetDateTime classStart = OffsetDateTime.of(2026, 1, 5, 8, 0, 0, 0, ZoneOffset.UTC);
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reservations (tutor_id, student_id, language_code, availability_id, time_start, "
                        + "time_end, state, price, currency) VALUES (?, ?, 'en', ?, ?, ?, 'CONFIRMED', ?, ?)",
                tutorId, studentId, oldAvailabilityId,
                Timestamp.from(classStart.toInstant()), Timestamp.from(classStart.plusHours(1).toInstant()),
                new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateAvailability(tutor, Collections.singletonList(
                new WeeklyTimeRange(TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0))));

        // Assert
        em.flush();
        final int stillThere = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM availability_rules WHERE availability_id = ?", Integer.class,
                oldAvailabilityId);
        assertEquals(1, stillThere);
    }

    /**
     * The old range is retired the same day (valid_until is an exclusive
     * bound in CURRENT_AVAILABILITY, set to CURRENT_DATE by
     * EXPIRE_AVAILABILITY — never a day the row's own valid_from could be
     * after, so it never violates the valid_until >= valid_from check):
     * only the newly created range remains current today.
     */
    @Test
    void updateAvailabilityMakesTheNewRangeCurrentlyAvailable() {
        // Arrange
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertAvailability(tutorId, MONDAY, "08:00:00", "09:30:00");
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updateAvailability(tutor, Collections.singletonList(
                new WeeklyTimeRange(TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0))));

        // Assert
        em.flush();
        final List<Short> currentWeekdays = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT weekday FROM availability_rules a WHERE a.tutor_id = ? AND "
                        + TutorJpaDao.CURRENT_AVAILABILITY,
                Short.class, tutorId);
        assertTrue(currentWeekdays.contains(TUESDAY));
        assertFalse(currentWeekdays.contains(MONDAY));
    }

    // ---- search / count: published only ----------------------------------

    @Test
    void searchIgnoresUnpublishedProfiles() {
        // Arrange
        final long visible = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        tutorWith("draft@example.com", "Draft", false, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().build());

        // Assert
        assertEquals(Collections.singletonList(visible), idsOf(found));
    }

    @Test
    void countIgnoresUnpublishedProfiles() {
        // Arrange
        tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        tutorWith("draft@example.com", "Draft", false, Modality.VIRTUAL, "en");

        // Act
        final int count = tutorDao.count(criteria().build());

        // Assert
        assertEquals(1, count);
    }

    // ---- search / count: language ----------------------------------------

    @Test
    void searchFiltersByLanguage() {
        // Arrange
        final long english = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "pt");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().language(Language.EN).build());

        // Assert
        assertEquals(Collections.singletonList(english), idsOf(found));
    }

    @Test
    void countFiltersByLanguage() {
        // Arrange
        tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "pt");

        // Act
        final int count = tutorDao.count(criteria().language(Language.EN).build());

        // Assert
        assertEquals(1, count);
    }

    @Test
    void searchFiltersByTheMinimumLevelTheTutorReaches() {
        // Arrange
        final long advanced = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(advanced, null, "Advanced", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(advanced, "en", "B2", "C2", "8000");
        final long beginner = insertUser(BRUNO_EMAIL, "Bruno Lima");
        insertProfile(beginner, null, "Beginners", true, Modality.VIRTUAL, null, FEBRUARY);
        insertLanguage(beginner, "en", "A1", "B1", "5000");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().minLevel(ProficiencyLevel.C1).build());

        // Assert
        assertEquals(Collections.singletonList(advanced), idsOf(found));
    }

    @Test
    void searchFiltersByStudentLanguagesMatchingAny() {
        // Arrange
        final long[] ids = insertForYouScenario();

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().studentLanguages(learningEnAndPt()).build());

        // Assert
        assertEquals(Arrays.asList(ids[1], ids[0]), idsOf(found));
    }

    @Test
    void countFiltersByStudentLanguagesMatchingAny() {
        // Arrange
        insertForYouScenario();

        // Act
        final int count = tutorDao.count(criteria().studentLanguages(learningEnAndPt()).build());

        // Assert
        assertEquals(2, count);
    }

    @Test
    void searchSuggestedForAStudentOmitsTheirOwnTutorProfile() {
        // Arrange
        final long[] ids = insertForYouScenario();

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(
                criteria().studentLanguages(learningEnAndPt()).suggestedForUserId(ids[0]).build());

        // Assert
        assertEquals(Collections.singletonList(ids[1]), idsOf(found));
    }

    @Test
    void countSuggestedForAStudentOmitsTheirOwnTutorProfile() {
        // Arrange
        final long[] ids = insertForYouScenario();

        // Act
        final int count = tutorDao.count(
                criteria().studentLanguages(learningEnAndPt()).suggestedForUserId(ids[0]).build());

        // Assert
        assertEquals(1, count);
    }

    // ---- search / count: modality and neighborhood -----------------------

    @Test
    void searchFiltersByModality() {
        // Arrange
        tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        final long presencial = tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.PRESENCIAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().modalities(EnumSet.of(Modality.PRESENCIAL)).build());

        // Assert
        assertEquals(Collections.singletonList(presencial), idsOf(found));
    }

    @Test
    void searchByModalityIncludesTutorsOfferingBoth() {
        // Arrange
        final long both = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(both, null, "Both", true, Modality.VIRTUAL, null, JANUARY);
        insertModality(both, Modality.PRESENCIAL);
        insertLanguage(both, "en", "A1", "C2", "8000");
        tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().modalities(EnumSet.of(Modality.PRESENCIAL)).build());

        // Assert
        assertEquals(Collections.singletonList(both), idsOf(found));
    }

    @Test
    void searchFiltersByNeighborhood() {
        // Arrange
        final long palermo = tutorInNeighborhood(CARLA_EMAIL, "Carla Diaz", PALERMO.getId());
        tutorInNeighborhood(BRUNO_EMAIL, "Bruno Lima", BELGRANO.getId());

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().neighborhoodId(PALERMO.getId()).build());

        // Assert
        assertEquals(Collections.singletonList(palermo), idsOf(found));
    }

    @Test
    void countFiltersByNeighborhood() {
        // Arrange
        tutorInNeighborhood(CARLA_EMAIL, "Carla Diaz", PALERMO.getId());
        tutorInNeighborhood(BRUNO_EMAIL, "Bruno Lima", BELGRANO.getId());

        // Act
        final int count = tutorDao.count(criteria().neighborhoodId(PALERMO.getId()).build());

        // Assert
        assertEquals(1, count);
    }

    @Test
    void searchReturnsAVirtualTutorWithoutNeighborhood() {
        // Arrange
        final long virtual = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().build());

        // Assert
        assertEquals(Collections.singletonList(virtual), idsOf(found));
        assertNull(tutorsOf(found).get(0).getNeighborhood());
    }

    // ---- search / count: price -------------------------------------------

    @Test
    void searchFiltersByMaxHourlyRate() {
        // Arrange
        final long cheap = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(cheap, null, "Cheap", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(cheap, "en", "A1", "B1", "5000");
        final long expensive = insertUser(BRUNO_EMAIL, "Bruno Lima");
        insertProfile(expensive, null, "Expensive", true, Modality.VIRTUAL, null, FEBRUARY);
        insertLanguage(expensive, "en", "A1", "B1", "12000");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().maxHourlyRate(new BigDecimal("8000")).build());

        // Assert
        assertEquals(Collections.singletonList(cheap), idsOf(found));
    }

    @Test
    void countFiltersByMaxHourlyRate() {
        // Arrange
        final long cheap = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(cheap, null, "Cheap", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(cheap, "en", "A1", "B1", "5000");
        final long expensive = insertUser(BRUNO_EMAIL, "Bruno Lima");
        insertProfile(expensive, null, "Expensive", true, Modality.VIRTUAL, null, FEBRUARY);
        insertLanguage(expensive, "en", "A1", "B1", "12000");

        // Act
        final int count = tutorDao.count(criteria().maxHourlyRate(new BigDecimal("8000")).build());

        // Assert
        assertEquals(1, count);
    }

    // ---- search / count: free text ---------------------------------------

    @ParameterizedTest
    @CsvSource({ "carla, true", "conversacion, true", "CARLA, true", "aleman, false" })
    void searchMatchesTheQueryAgainstNameAndPresentation(final String query, final boolean matches) {
        // Arrange
        final long id = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(id, null, "Clases de conversacion", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(id, "en", "A1", "C2", "8000");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().query(query).build());

        // Assert
        assertEquals(matches ? 1 : 0, tutorsOf(found).size()
);
    }

    @ParameterizedTest
    @CsvSource({ "carla, 1", "conversacion, 1", "CARLA, 1", "aleman, 0" })
    void countMatchesTheQueryAgainstNameAndPresentation(final String query, final int expected) {
        // Arrange
        final long id = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(id, null, "Clases de conversacion", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(id, "en", "A1", "C2", "8000");

        // Act
        final int count = tutorDao.count(criteria().query(query).build());

        // Assert
        assertEquals(expected, count);
    }

    /**
     * "aleman" is in neither name nor presentation: only the queryLanguage OR
     * matches.
     */
    @Test
    void searchMatchesTheQueryLanguageEvenWhenTheTextDoesNot() {
        // Arrange
        final long german = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(german, null, "Clases de conversacion", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(german, "de", "A1", "C2", "8000");
        tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().query("aleman").queryLanguage(Language.DE).build());

        // Assert
        assertEquals(Collections.singletonList(german), idsOf(found));
    }

    @Test
    void countMatchesTheQueryLanguageEvenWhenTheTextDoesNot() {
        // Arrange
        final long german = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(german, null, "Clases de conversacion", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(german, "de", "A1", "C2", "8000");
        tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "en");

        // Act
        final int count = tutorDao.count(criteria().query("aleman").queryLanguage(Language.DE).build());

        // Assert
        assertEquals(1, count);
    }

    /** Without escaping, "%" would match every tutor. */
    @ParameterizedTest
    @ValueSource(strings = { "%", "carl_" })
    void searchEscapesLikeWildcards(final String wildcard) {
        // Arrange
        final long id = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(id, null, "Clases de conversacion", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(id, "en", "A1", "C2", "8000");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().query(wildcard).build());

        // Assert
        assertTrue(found.isEmpty());
    }

    // ---- search: availability --------------------------------------------

    @ParameterizedTest(name = "weekday={0} timeBand={1} -> {2}")
    @CsvSource({
            "0, ,        carla@example.com",
            " , EVENING, bruno@example.com"
    })
    void searchFiltersByWeekdayOrTimeBand(final Short weekday, final TimeBand timeBand, final String expectedEmail) {
        // Arrange
        insertMondayMorningAndTuesdayEveningTutors();

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().weekday(weekday).timeBand(timeBand).build());

        // Assert
        assertEquals(1, tutorsOf(found).size()
);
        assertEquals(expectedEmail, tutorsOf(found).get(0).getUser().getEmail());
    }

    /**
     * Monday is only morning and the evening is only Tuesday: nobody offers both
     * together.
     */
    @Test
    void searchByWeekdayAndTimeBandRequiresBothOnTheSameTutor() {
        // Arrange
        insertMondayMorningAndTuesdayEveningTutors();

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().weekday(MONDAY).timeBand(TimeBand.EVENING).build());

        // Assert
        assertTrue(found.isEmpty());
    }

    // ---- search: ordering and pagination ---------------------------------

    @ParameterizedTest
    @CsvSource({ "NEWEST, Bruno Lima", "NAME, Ana Torres", "PRICE, Bruno Lima" })
    void searchOrdersByTheRequestedField(final TutorSortField sortField, final String firstName) {
        // Arrange
        final long carla = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(carla, null, "First", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(carla, "en", "A1", "C2", "9000");
        final long bruno = insertUser(BRUNO_EMAIL, "Bruno Lima");
        insertProfile(bruno, null, "Second", true, Modality.VIRTUAL, null, MARCH);
        insertLanguage(bruno, "en", "A1", "C2", "4000");
        final long ana = insertUser("ana.torres@example.com", "Ana Torres");
        insertProfile(ana, null, "Third", true, Modality.VIRTUAL, null, FEBRUARY);
        insertLanguage(ana, "en", "A1", "C2", "7000");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().sortField(sortField)
                .sortDirection(sortField.getDefaultDirection()).build());

        // Assert
        assertEquals(3, tutorsOf(found).size()
);
        assertEquals(firstName, tutorsOf(found).get(0).getUser().getName());
    }

    /**
     * A tutor with two languages takes one slot of the page and comes with both
     * loaded.
     */
    @ParameterizedTest
    @CsvSource({ "1, bruno@example.com, 1", "2, carla@example.com, 2" })
    void searchPaginatesWithoutSplittingATutorAcrossPages(final int page, final String expectedEmail,
            final int expectedLanguages) {
        // Arrange
        insertTwoTutorsOneWithTwoLanguages();

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().pageSize(1).page(page).build());

        // Assert
        assertEquals(1, tutorsOf(found).size()
);
        assertEquals(expectedEmail, tutorsOf(found).get(0).getUser().getEmail());
        assertEquals(expectedLanguages, tutorsOf(found).get(0).getLanguages().size());
    }

    /**
     * Tutors tied on the sort column fall back to the tutor id, in the same
     * direction: every page is stable and no tutor is repeated or skipped.
     */
    @ParameterizedTest
    @CsvSource({
            "NEWEST, 1, dora@example.com", "NEWEST, 2, bruno@example.com", "NEWEST, 3, carla@example.com",
            "PRICE, 1, carla@example.com", "PRICE, 2, bruno@example.com", "PRICE, 3, dora@example.com",
            "AFFINITY, 1, dora@example.com", "AFFINITY, 2, bruno@example.com", "AFFINITY, 3, carla@example.com"
    })
    void searchBreaksSortTiesByTutorId(final TutorSortField sortField, final int page, final String expectedEmail) {
        // Arrange
        tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "en");
        tutorWith("dora@example.com", "Dora Ruiz", true, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().sortField(sortField)
                .sortDirection(sortField.getDefaultDirection()).pageSize(1).page(page).build());

        // Assert
        assertEquals(1, tutorsOf(found).size());
        assertEquals(expectedEmail, tutorsOf(found).get(0).getUser().getEmail());
    }

    @Test
    void countIsNotInflatedByATutorsMultipleLanguages() {
        // Arrange
        insertTwoTutorsOneWithTwoLanguages();

        // Act
        final int count = tutorDao.count(criteria().build());

        // Assert
        assertEquals(2, count);
    }

    /** The showcase price is the cheapest language the tutor teaches. */
    @Test
    void searchLoadsEveryLanguageEvenWhenFilteringByOne() {
        // Arrange
        final long carla = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(carla, null, "First", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(carla, "en", "B1", "C2", "9000");
        insertLanguage(carla, "de", "A1", "A2", "6000");

        // Act
        final PageDTO<TutorMatchDTO> found = tutorDao.search(criteria().language(Language.DE).build());

        // Assert
        assertEquals(1, tutorsOf(found).size()
);
        assertEquals(2, tutorsOf(found).get(0).getLanguages().size());
        assertEquals(0, new BigDecimal("6000").compareTo(tutorsOf(found).get(0).getHourlyRate()));
    }

    // ---- findPublishedById -----------------------------------------------

    @Test
    void findPublishedByIdLoadsUserAndLanguages() {
        // Arrange
        final long carla = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(carla, null, "Clases de conversacion", true, Modality.PRESENCIAL, PALERMO.getId(), JANUARY);
        insertLanguage(carla, "en", "B1", "C2", "9000");

        // Act
        final Optional<Tutor> found = tutorDao.findPublishedById(carla);

        // Assert
        final Tutor tutor = found.orElseThrow(AssertionError::new);
        assertEquals("Carla Diaz", tutor.getUser().getName());
        assertEquals(CARLA_EMAIL, tutor.getUser().getEmail());
        assertEquals(Collections.singleton(Modality.PRESENCIAL), tutor.getModalities());
        assertEquals(PALERMO, tutor.getNeighborhood());
        assertEquals("Palermo", tutor.getNeighborhood().getName());
        assertEquals(1, tutor.getLanguages().size());
        assertEquals(Language.EN, tutor.getLanguages().get(0).getLanguage());
    }

    /**
     * One photo per user: the tutor page shows the photo on the users row, there is
     * no tutor-side copy.
     */
    @Test
    void findPublishedByIdCarriesTheUsersProfilePhoto() {
        // Arrange
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO images (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                "image/png", 3, new byte[] { 1, 2, 3 });
        final long imageId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(image_id) FROM images", Long.class);
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE users SET profile_image_id = ? WHERE user_id = ?", imageId, tutorId);
        insertProfile(tutorId, null, "My presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(tutorId, "en", "B1", "C2", "9000");

        // Act
        final Optional<Tutor> found = tutorDao.findPublishedById(tutorId);

        // Assert
        assertEquals(imageId, found.orElseThrow(AssertionError::new).getProfileImageId());
    }

    @Test
    void findPublishedByIdDoesNotReturnDrafts() {
        // Arrange
        final long draft = tutorWith("draft@example.com", "Draft", false, Modality.VIRTUAL, "en");

        // Act
        final Optional<Tutor> found = tutorDao.findPublishedById(draft);

        // Assert
        assertFalse(found.isPresent());
    }

    // ---- findById / updatePublished: pausing a publication ----------------

    @Test
    void findByIdReturnsAPausedProfileWithItsLanguages() {
        // Arrange
        final long paused = tutorWith(CARLA_EMAIL, "Carla Diaz", false, Modality.VIRTUAL, "en");

        // Act
        final Optional<Tutor> found = tutorDao.findById(paused);

        // Assert
        final Tutor tutor = found.orElseThrow(AssertionError::new);
        assertFalse(tutor.isPublished());
        assertEquals(Language.EN, tutor.getLanguages().get(0).getLanguage());
    }

    @Test
    void findCurrentAvailabilityReturnsActiveSlotsOrderedByWeekdayAndStart() {
        // Arrange
        final long carla = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertAvailability(carla, WEDNESDAY, "10:00:00", "12:00:00");
        insertAvailability(carla, MONDAY, "14:00:00", "16:00:00");
        insertAvailability(carla, MONDAY, "08:00:00", "11:00:00");
        insertExpiredAvailability(carla, FRIDAY, "09:00:00", "12:00:00");

        // Act
        final List<WeeklyTimeRange> availability = tutorDao.findCurrentAvailability(carla);

        // Assert
        assertEquals(List.of(
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(11, 0)),
                new WeeklyTimeRange(MONDAY, LocalTime.of(14, 0), LocalTime.of(16, 0)),
                new WeeklyTimeRange(WEDNESDAY, LocalTime.of(10, 0), LocalTime.of(12, 0))),
                availability);
    }

    @Test
    void findByIdReturnsNothingForAUserWithoutAProfile() {
        // Arrange: the owning user exists, but never published a profile.

        // Act
        final Optional<Tutor> found = tutorDao.findById(tutorId);

        // Assert
        assertFalse(found.isPresent());
    }

    // ---- findByIdForUpdate: the booking lock --------------------------------

    @Test
    void findByIdForUpdateReturnsThePausedProfileWithItsLanguages() {
        // Arrange
        final long paused = tutorWith(CARLA_EMAIL, "Carla Diaz", false, Modality.VIRTUAL, "en");

        // Act
        final Optional<Tutor> found = tutorDao.findByIdForUpdate(paused);

        // Assert
        final Tutor tutor = found.orElseThrow(AssertionError::new);
        assertEquals(paused, tutor.getId());
        assertFalse(tutor.isPublished());
        assertEquals(Language.EN, tutor.getLanguages().get(0).getLanguage());
    }

    @Test
    void findByIdForUpdateReturnsNothingForAUserWithoutAProfile() {
        // Arrange: the owning user exists, but never published a profile.

        // Act
        final Optional<Tutor> found = tutorDao.findByIdForUpdate(tutorId);

        // Assert
        assertFalse(found.isPresent());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void updatePublishedStoresTheNewState(final boolean published) {
        // Arrange
        insertProfile(tutorId, null, "My presentation", !published, Modality.VIRTUAL, null, JANUARY);
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updatePublished(tutor, published);

        // Assert
        em.flush();
        assertEquals(published, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT published FROM tutor_profiles WHERE tutor_id = ?", Boolean.class, tutorId));
    }

    @Test
    void updatePublishedKeepsTheRestOfTheProfile() {
        // Arrange
        insertProfile(tutorId, "Headline", "My presentation", true, Modality.PRESENCIAL, BELGRANO.getId(), JANUARY);
        insertLanguage(tutorId, "en", "A1", "C2", "7000");
        insertAvailability(tutorId, MONDAY, "08:00:00", "11:00:00");
        final Tutor tutor = em.find(Tutor.class, tutorId);

        // Act
        tutorDao.updatePublished(tutor, false);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT headline, presentation, neighborhood_id FROM tutor_profiles WHERE tutor_id = ?", tutorId);
        assertEquals("Headline", row.get("headline"));
        assertEquals("My presentation", row.get("presentation"));
        assertEquals(BELGRANO.getId(), ((Number) row.get("neighborhood_id")).longValue());
        assertEquals(1, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM tutor_languages WHERE tutor_id = ?", Integer.class, tutorId));
        assertEquals(1, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM availability_rules WHERE tutor_id = ?", Integer.class, tutorId));
    }

    // ---- search sorted by affinity (the search assistant) -------------------

    @Test
    void searchByAffinityRanksTheTutorsOfTheFilteredLanguage() {
        // Arrange: t1 and t2 teach EN (different affinities), t3 teaches DE
        final long t1 = insertUser("t1@example.com", "Tutor One");
        insertProfile(t1, null, "Presentation 1", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(t1, "en", "A1", "C2", "5000");

        final long t2 = insertUser("t2@example.com", "Tutor Two");
        insertProfile(t2, null, "Presentation 2", true, Modality.PRESENCIAL, null, FEBRUARY);
        insertLanguage(t2, "en", "C1", "C2", "15000");

        final long t3 = insertUser("t3@example.com", "Tutor Three");
        insertProfile(t3, null, "Presentation 3", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(t3, "de", "A1", "C2", "4000");

        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .level(ProficiencyLevel.A1)
                .modality(Modality.VIRTUAL)
                .maxHourlyRate(new BigDecimal("6000"))
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert: t3 does not teach EN; t1 meets the 3 preferences, t2 none but still teaches EN
        assertEquals(Arrays.asList(t1, t2), idsOf(matches));
        assertEquals(100, matches.getItems().get(0).getAffinityPercent());
        assertEquals(0, matches.getItems().get(1).getAffinityPercent());
    }

    @Test
    void searchByAffinityIsEmptyWhenNoTutorTeachesTheFilteredLanguage() {
        // Arrange
        final long t1 = insertUser("t1@example.com", "Tutor One");
        insertProfile(t1, null, "Presentation 1", true, Modality.PRESENCIAL, null, JANUARY);
        insertLanguage(t1, "de", "C1", "C2", "12000");
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .level(ProficiencyLevel.A1)
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertTrue(matches.getItems().isEmpty());
        assertEquals(0, matches.getTotalItems());
    }

    @ParameterizedTest
    @CsvSource({ "LEGAL,100", "BUSINESS,0", "BUSINESS;LEGAL,100" })
    void searchByAffinityCountsTheCategoriesWhenTheTutorHasAnyOfThem(
            final String chosen, final int expectedAffinity) {
        // Arrange
        final long tutor = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(tutor, TutorCategory.LEGAL);
        insertCategory(tutor, TutorCategory.HEALTH);
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .categories(categoriesOf(chosen))
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(expectedAffinity, affinityOf(matches.getItems(), tutor));
    }

    @ParameterizedTest
    @CsvSource({ "A2,0", "B1,100", "B2,100", "C1,0" })
    void searchByAffinityCountsTheLevelOnlyWhenTheTutorRangeCoversIt(
            final ProficiencyLevel level, final int expectedAffinity) {
        // Arrange
        final long tutor = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(tutor, null, "Presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(tutor, "en", "B1", "B2", "8000");
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .level(level)
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(expectedAffinity, affinityOf(matches.getItems(), tutor));
    }

    @ParameterizedTest
    @CsvSource({
            "MORNING,07:00:00,09:00:00,100",
            "MORNING,11:00:00,13:00:00,100",
            "MORNING,12:00:00,14:00:00,0",
            "AFTERNOON,19:00:00,21:00:00,0",
            "EVENING,19:00:00,21:00:00,100"
    })
    void searchByAffinityCountsTheTimeBandOnlyWhenASlotOverlapsIt(final TimeBand band, final String slotStart,
            final String slotEnd, final int expectedAffinity) {
        // Arrange
        final long tutor = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertAvailability(tutor, MONDAY, slotStart, slotEnd);
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .timeBands(Collections.singleton(band))
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(expectedAffinity, affinityOf(matches.getItems(), tutor));
    }

    @ParameterizedTest
    @CsvSource({ "0,0", "4,0", "5,100", "6,100" })
    void searchByAffinityCountsWeekendOnlyForSaturdayAndSundaySlots(
            final short weekday, final int expectedAffinity) {
        // Arrange
        final long tutor = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertAvailability(tutor, weekday, "10:00:00", "11:00:00");
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .weekend(true)
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(expectedAffinity, affinityOf(matches.getItems(), tutor));
    }

    @Test
    void searchByAffinityIgnoresExpiredAvailability() {
        // Arrange
        final long tutor = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertExpiredAvailability(tutor, MONDAY, "08:00:00", "10:00:00");
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .timeBands(Collections.singleton(TimeBand.MORNING))
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(0, affinityOf(matches.getItems(), tutor));
    }

    @ParameterizedTest
    @CsvSource({ "5000,0", "6000,100", "7000,100" })
    void searchByAffinityCountsThePriceOnlyWhenTheRateIsWithinBudget(
            final BigDecimal maxPrice, final int expectedAffinity) {
        // Arrange
        final long tutor = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(tutor, null, "Presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(tutor, "en", "A1", "C2", "6000");
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .maxHourlyRate(maxPrice)
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(expectedAffinity, affinityOf(matches.getItems(), tutor));
    }

    /**
     * The German row is cheap and covers C1, but the search filters by English:
     * neither preference may be met through a language that was not chosen.
     */
    @Test
    void searchByAffinityEvaluatesLevelAndPriceOnTheFilteredLanguageOnly() {
        // Arrange
        final long tutor = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(tutor, null, "Presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(tutor, "en", "A1", "A2", "9000");
        insertLanguage(tutor, "de", "A1", "C2", "1000");
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .level(ProficiencyLevel.C1)
                .maxHourlyRate(new BigDecimal("2000"))
                .build()).build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(0, affinityOf(matches.getItems(), tutor));
    }

    /** Without a language filter, the level and price preferences are met by any language the tutor teaches. */
    @Test
    void searchByAffinityWithoutALanguageEvaluatesLevelAndPriceOnAnyLanguage() {
        // Arrange
        final long tutor = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(tutor, null, "Presentation", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(tutor, "en", "A1", "A2", "9000");
        insertLanguage(tutor, "de", "A1", "C2", "1000");
        final TutorSearchCriteriaDTO criteria = criteria()
                .sortField(TutorSortField.AFFINITY)
                .sortDirection(TutorSortField.AFFINITY.getDefaultDirection())
                .preferences(TutorPreferencesDTO.builder()
                        .level(ProficiencyLevel.C1)
                        .maxHourlyRate(new BigDecimal("2000"))
                        .build())
                .build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(100, affinityOf(matches.getItems(), tutor));
    }

    /**
     * The filters still leave tutors out, and a filter and a preference on the
     * same thing (categories here) do not clash: each binds its own parameter.
     */
    @Test
    void searchByAffinityKeepsTheFilters() {
        // Arrange
        final long legal = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(legal, TutorCategory.LEGAL);
        insertCategory(legal, TutorCategory.HEALTH);
        final long health = tutorWith(BRUNO_EMAIL, "Bruno Gomez", true, Modality.VIRTUAL, "en");
        insertCategory(health, TutorCategory.HEALTH);
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.builder()
                .categories(EnumSet.of(TutorCategory.LEGAL))
                .build())
                .categories(EnumSet.of(TutorCategory.HEALTH))
                .build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(Arrays.asList(legal, health), idsOf(matches));
        assertEquals(100, affinityOf(matches.getItems(), legal));
        assertEquals(0, affinityOf(matches.getItems(), health));
    }

    /** Equal affinities show the newest profile first; the page bounds tutors, and the total counts them all. */
    @ParameterizedTest
    @CsvSource({ "1,bruno@example.com", "2,carla@example.com" })
    void searchByAffinityBreaksTiesByNewestAndPaginates(final int page, final String expectedEmail) {
        // Arrange
        final long carla = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(carla, null, "Older", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(carla, "en", "A1", "C2", "5000");
        insertLanguage(carla, "de", "A1", "C2", "5000");
        final long bruno = insertUser(BRUNO_EMAIL, "Bruno Gomez");
        insertProfile(bruno, null, "Newer", true, Modality.VIRTUAL, null, FEBRUARY);
        insertLanguage(bruno, "en", "A1", "C2", "5000");
        final TutorSearchCriteriaDTO criteria = byAffinityInEnglish(TutorPreferencesDTO.NONE)
                .pageSize(1)
                .page(page)
                .build();

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria);

        // Assert
        assertEquals(1, matches.getItems().size());
        assertEquals(expectedEmail, matches.getItems().get(0).getTutor().getUser().getEmail());
        assertEquals(2, matches.getTotalItems());
    }

    @Test
    void searchNotSortedByAffinityLeavesItNull() {
        // Arrange
        final long tutor = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria()
                .preferences(TutorPreferencesDTO.builder().modality(Modality.VIRTUAL).build())
                .build());

        // Assert
        assertEquals(Collections.singletonList(tutor), idsOf(matches));
        assertNull(matches.getItems().get(0).getAffinityPercent());
    }

    @Test
    void searchByAffinityIgnoresUnpublishedProfiles() {
        // Arrange
        final long visible = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        tutorWith("draft@example.com", "Draft", false, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(byAffinityInEnglish(TutorPreferencesDTO.NONE).build());

        // Assert
        assertEquals(Collections.singletonList(visible), idsOf(matches));
    }

    @Test
    void searchOmitsTheExcludedUser() {
        // Arrange
        final long own = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        final long other = tutorWith("other@example.com", "Other", true, Modality.VIRTUAL, "en");

        // Act
        final PageDTO<TutorMatchDTO> matches = tutorDao.search(criteria().excludeUserId(own).build());

        // Assert
        assertEquals(Collections.singletonList(other), idsOf(matches));
        assertEquals(1, matches.getTotalItems());
    }

    @Test
    void deleteProfileOfExistingTutor() {
        // Arrange
        final long carla = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(carla, null, "First", true, Modality.VIRTUAL, null, JANUARY);

        // Act
        final boolean deleted = tutorDao.delete(carla);

        // Assert
        em.flush();
        assertTrue(deleted);
        assertEquals(0, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM tutor_profiles WHERE tutor_id = ?", Integer.class, carla));
    }

    // ---- fixture helpers (raw SQL only) ----------------------------------

    private static int affinityOf(final List<TutorMatchDTO> matches, final long tutorId) {
        return matches.stream()
                .filter(match -> match.getTutor().getId() == tutorId)
                .mapToInt(TutorMatchDTO::getAffinityPercent)
                .findFirst()
                .orElse(-1);
    }

    private static TutorSearchCriteriaDTO.Builder criteria() {
        return TutorSearchCriteriaDTO.builder();
    }

    /** What the search assistant sends: tutors of English, ranked by these preferences. */
    private static TutorSearchCriteriaDTO.Builder byAffinityInEnglish(final TutorPreferencesDTO preferences) {
        return criteria()
                .language(Language.EN)
                .preferences(preferences)
                .sortField(TutorSortField.AFFINITY)
                .sortDirection(TutorSortField.AFFINITY.getDefaultDirection());
    }

    private static List<Tutor> tutorsOf(final PageDTO<TutorMatchDTO> matches) {
        return matches.getItems().stream().map(TutorMatchDTO::getTutor).collect(Collectors.toList());
    }

    private static List<Long> idsOf(final PageDTO<TutorMatchDTO> matches) {
        return tutorsOf(matches).stream().map(Tutor::getId).collect(Collectors.toList());
    }

    private List<String> storedModalities() {
        return jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT modality FROM tutor_modalities WHERE tutor_id = ? ORDER BY modality", String.class, tutorId);
    }

    private List<String> storedCategories() {
        return jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT category FROM tutor_categories WHERE tutor_id = ? ORDER BY category", String.class, tutorId);
    }

    /**
     * A student learning EN at B1 and PT at B2. Only carla (EN up to C2) and
     * diego (PT up to C2) reach either of those; bruno's PT tops out at B1
     * (below B2) and the german tutor teaches neither language.
     */
    private static List<StudentLanguage> learningEnAndPt() {
        return Arrays.asList(
                new StudentLanguage(Language.EN, ProficiencyLevel.B1, null),
                new StudentLanguage(Language.PT, ProficiencyLevel.B2, null));
    }

    /**
     * @return {carla's id, diego's id}, the two tutors {@link #learningEnAndPt()}
     *         matches.
     */
    private long[] insertForYouScenario() {
        final long carla = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(carla, null, "English tutor", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(carla, "en", "B1", "C2", "8000");
        final long bruno = insertUser(BRUNO_EMAIL, "Bruno Lima");
        insertProfile(bruno, null, "Beginner Portuguese", true, Modality.VIRTUAL, null, FEBRUARY);
        insertLanguage(bruno, "pt", "A1", "B1", "5000");
        final long diego = insertUser("diego@example.com", "Diego Fer");
        insertProfile(diego, null, "Advanced Portuguese", true, Modality.VIRTUAL, null, MARCH);
        insertLanguage(diego, "pt", "A1", "C2", "6000");
        tutorWith("greta@example.com", "Greta Wolf", true, Modality.VIRTUAL, "de");
        return new long[] { carla, diego };
    }

    private void insertTwoTutorsOneWithTwoLanguages() {
        final long carla = insertUser(CARLA_EMAIL, "Carla Diaz");
        insertProfile(carla, null, "First", true, Modality.VIRTUAL, null, JANUARY);
        insertLanguage(carla, "en", "B1", "C2", "9000");
        insertLanguage(carla, "de", "A1", "A2", "9000");
        final long bruno = insertUser(BRUNO_EMAIL, "Bruno Lima");
        insertProfile(bruno, null, "Second", true, Modality.VIRTUAL, null, MARCH);
        insertLanguage(bruno, "en", "A1", "C2", "4000");
    }

    /** Carla: BUSINESS. Bruno: LEGAL. Diego: none. */
    private void insertBusinessLegalAndUncategorizedTutors() {
        final long carla = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertCategory(carla, TutorCategory.BUSINESS);
        final long bruno = tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "en");
        insertCategory(bruno, TutorCategory.LEGAL);
        tutorWith("diego@example.com", "Diego Fer", true, Modality.VIRTUAL, "en");
    }

    /** "BUSINESS;LEGAL" into the set of both, for the CSV sources. */
    private static Set<TutorCategory> categoriesOf(final String semicolonSeparated) {
        return Arrays.stream(semicolonSeparated.split(";"))
                .map(TutorCategory::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(TutorCategory.class)));
    }

    private void insertMondayMorningAndTuesdayEveningTutors() {
        final long mondayMorning = tutorWith(CARLA_EMAIL, "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertAvailability(mondayMorning, MONDAY, "08:00:00", "11:00:00");
        final long tuesdayEvening = tutorWith(BRUNO_EMAIL, "Bruno Lima", true, Modality.VIRTUAL, "en");
        insertAvailability(tuesdayEvening, TUESDAY, "19:00:00", "22:00:00");
    }

    private long tutorWith(final String email, final String name, final boolean published,
            final Modality modality, final String languageCode) {
        final long id = insertUser(email, name);
        insertProfile(id, null, "Presentation of " + name, published, modality, null, JANUARY);
        insertLanguage(id, languageCode, "A1", "C2", "8000");
        return id;
    }

    private long tutorInNeighborhood(final String email, final String name, final long neighborhoodId) {
        final long id = insertUser(email, name);
        insertProfile(id, null, "Presentation of " + name, true, Modality.PRESENCIAL, neighborhoodId, JANUARY);
        insertLanguage(id, "en", "A1", "C2", "8000");
        return id;
    }

    private long insertUser(final String email, final String name) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, name, "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private void insertProfile(final long id, final String headline, final String presentation,
            final boolean published, final Modality modality, final Long neighborhoodId,
            final OffsetDateTime createdAt) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, headline, presentation, published, minutes_per_class, "
                        + "min_advance_days, max_advance_days, "
                        + "neighborhood_id, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, headline, presentation, published, 60, 1, 30, neighborhoodId, Timestamp.from(createdAt.toInstant()));
        insertModality(id, modality);
    }

    private void insertModality(final long id, final Modality modality) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_modalities (tutor_id, modality) VALUES (?, ?)", id, modality.name());
    }

    private void insertCategory(final long id, final TutorCategory category) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_categories (tutor_id, category) VALUES (?, ?)", id, category.name());
    }

    private void insertLanguage(final long id, final String languageCode, final String minLevel,
            final String maxLevel, final String hourlyRate) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                id, languageCode, minLevel, maxLevel, new BigDecimal(hourlyRate), TutorLanguage.DEFAULT_CURRENCY);
    }

    private long insertCertificate() {
        final byte[] bytes = {0x25, 0x50, 0x44, 0x46, 0x2D};
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO certificates (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                "application/pdf", bytes.length, bytes);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(certificate_id) FROM certificates", Long.class);
    }

    private long insertLanguageWithCertificate(final long id, final String languageCode, final String minLevel,
            final String maxLevel, final long certificateId, final boolean verified) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency, "
                        + "certificate_id, certificate_verified) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                id, languageCode, minLevel, maxLevel, new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY,
                certificateId, verified);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT tutor_language_id FROM tutor_languages WHERE tutor_id = ? AND language_code = ?",
                Long.class, id, languageCode);
    }

    private Map<String, Object> languageRow(final long id, final String languageCode) {
        return jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT certificate_id, certificate_verified FROM tutor_languages "
                        + "WHERE tutor_id = ? AND language_code = ?", id, languageCode);
    }

    private void insertAvailability(final long id, final short weekday, final String start, final String end) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO availability_rules (tutor_id, weekday, time_start, time_end) VALUES (?, ?, ?, ?)",
                id, weekday, Time.valueOf(start), Time.valueOf(end));
    }

    /** A slot retired yesterday: valid_until is an exclusive bound, so it is no longer current today. */
    private void insertExpiredAvailability(final long id, final short weekday, final String start, final String end) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO availability_rules (tutor_id, weekday, time_start, time_end, valid_from, valid_until) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                id, weekday, Time.valueOf(start), Time.valueOf(end),
                Date.valueOf(LocalDate.now().minusDays(10)), Date.valueOf(LocalDate.now().minusDays(1)));
    }
}
