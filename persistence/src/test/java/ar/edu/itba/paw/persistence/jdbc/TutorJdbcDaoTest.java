package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.Neighborhood;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.TutorSearchCriteria;
import ar.edu.itba.paw.model.TutorSortField;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El setup y las verificaciones van por SQL directo: un test tiene un solo
 * motivo de fallo, asi que no se usan metodos del propio DAO para armarlo.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class TutorJdbcDaoTest {

    private static final String EMAIL = "ana@example.com";
    private static final String NAME = "Ana Perez";
    private static final short MONDAY = 0;
    private static final short TUESDAY = 1;
    // Seeded by schema.sql: id 5 is Belgrano, id 22 is Palermo.
    private static final Neighborhood BELGRANO = new Neighborhood(5, "Belgrano");
    private static final Neighborhood PALERMO = new Neighborhood(22, "Palermo");

    @Autowired
    private TutorJdbcDao tutorDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long tutorId;

    @BeforeEach
    void insertOwningUser() {
        tutorId = insertUser(EMAIL, NAME);
    }

    private User owner() {
        return new User(tutorId, EMAIL, null, NAME, null, "es", "America/Argentina/Buenos_Aires",
                OffsetDateTime.now());
    }

    @Test
    void createProfileGuardaElPerfilConSuBarrio() {
        final Tutor tutor = tutorDao.createProfile(owner(), "Titular", "Mi presentacion", true,
                (short) 60, EnumSet.of(Modality.PRESENCIAL), BELGRANO, null);

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT headline, presentation, published, minutes_per_class, neighborhood_id, profile_image_id "
                + "FROM tutor_profiles WHERE tutor_id = ?", tutorId);

        assertEquals(tutorId, tutor.getId());
        assertEquals("Titular", row.get("headline"));
        assertEquals("Mi presentacion", row.get("presentation"));
        assertEquals(Boolean.TRUE, row.get("published"));
        assertEquals(60, ((Number) row.get("minutes_per_class")).intValue());
        assertEquals(BELGRANO.getId(), ((Number) row.get("neighborhood_id")).longValue());
        assertEquals(BELGRANO, tutor.getNeighborhood());
        assertNull(row.get("profile_image_id"));
    }

    @Test
    void createProfileGuardaNeighborhoodIdNuloParaElTutorVirtual() {
        tutorDao.createProfile(owner(), null, "Mi presentacion", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL), null, null);

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT neighborhood_id FROM tutor_profiles WHERE tutor_id = ?", tutorId);

        assertNull(row.get("neighborhood_id"));
    }

    @Test
    void createProfileInsertaTodasLasModalidadesOfrecidas() {
        tutorDao.createProfile(owner(), null, "Mi presentacion", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL, Modality.PRESENCIAL), BELGRANO, null);

        final List<String> modalities = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT modality FROM tutor_modalities WHERE tutor_id = ? ORDER BY modality", String.class, tutorId);

        assertEquals(Arrays.asList("PRESENCIAL", "VIRTUAL"), modalities);
    }

    @Test
    void createLanguagesInsertaTodosLosIdiomasEnUnSoloBatch() {
        tutorDao.createProfile(owner(), null, "Mi presentacion", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL), null, null);

        tutorDao.createLanguages(tutorId,
                Arrays.asList(
                        new LanguageOffer(Language.EN, ProficiencyLevel.B1, ProficiencyLevel.C1),
                        new LanguageOffer(Language.DE, ProficiencyLevel.A2, ProficiencyLevel.A1)),
                new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY);

        final List<Map<String, Object>> rows = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT language_code, min_level, max_level, hourly_rate, currency "
                + "FROM tutor_languages WHERE tutor_id = ? ORDER BY language_code", tutorId);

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
    void createAvailabilityGuardaUnaFilaPorFranja() {
        tutorDao.createProfile(owner(), null, "Mi presentacion", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL), null, null);

        tutorDao.createAvailability(tutorId, Collections.singletonList(
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 30))));

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT weekday, time_start, time_end FROM availability_rules WHERE tutor_id = ?", tutorId);

        assertEquals(MONDAY, ((Number) row.get("weekday")).shortValue());
        assertEquals(Time.valueOf(LocalTime.of(8, 0)), row.get("time_start"));
        assertEquals(Time.valueOf(LocalTime.of(9, 30)), row.get("time_end"));
    }

    @Test
    void updateProfileReemplazaPresentacionModalidadYBarrio() {
        tutorDao.createProfile(owner(), "Titular viejo", "Presentacion vieja", true,
                (short) 60, EnumSet.of(Modality.PRESENCIAL), BELGRANO, null);

        tutorDao.updateProfile(tutorId, "Titular nuevo", "Presentacion nueva",
                EnumSet.of(Modality.VIRTUAL), PALERMO, null);

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT headline, presentation, neighborhood_id FROM tutor_profiles WHERE tutor_id = ?", tutorId);
        assertEquals("Titular nuevo", row.get("headline"));
        assertEquals("Presentacion nueva", row.get("presentation"));
        assertEquals(PALERMO.getId(), ((Number) row.get("neighborhood_id")).longValue());

        final List<String> modalities = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT modality FROM tutor_modalities WHERE tutor_id = ?", String.class, tutorId);
        assertEquals(Collections.singletonList("VIRTUAL"), modalities);
    }

    @Test
    void updateLanguagesReemplazaAtomicamenteLosIdiomasOfrecidos() {
        tutorDao.createProfile(owner(), null, "Mi presentacion", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL), null, null);
        tutorDao.createLanguages(tutorId, Collections.singletonList(
                new LanguageOffer(Language.EN, ProficiencyLevel.A1, ProficiencyLevel.C2)),
                new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY);

        tutorDao.updateLanguages(tutorId, Collections.singletonList(
                new LanguageOffer(Language.DE, ProficiencyLevel.B1, ProficiencyLevel.B2)),
                new BigDecimal("9000"), TutorLanguage.DEFAULT_CURRENCY);

        final List<String> codes = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT language_code FROM tutor_languages WHERE tutor_id = ?", String.class, tutorId);
        assertEquals(Collections.singletonList("de"), codes);
    }

    @Test
    void updateAvailabilityNoBorraFilasReferenciadasPorUnaReservaExistente() {
        tutorDao.createProfile(owner(), null, "Mi presentacion", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL), null, null);
        tutorDao.createAvailability(tutorId, Collections.singletonList(
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 30))));
        final long oldAvailabilityId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT availability_id FROM availability_rules WHERE tutor_id = ?", Long.class, tutorId);
        final long studentId = insertUser("student-avail@example.com", "Student");
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reservations (tutor_id, student_id, language_code, availability_id, time_start, "
                + "time_end, state, price, currency) VALUES (?, ?, 'en', ?, ?, ?, 'CONFIRMED', ?, ?)",
                tutorId, studentId, oldAvailabilityId,
                Timestamp.valueOf("2026-01-05 08:00:00"), Timestamp.valueOf("2026-01-05 09:00:00"),
                new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY);

        // Would throw a FK violation (ON DELETE RESTRICT from reservations)
        // if this replaced availability_rules with a DELETE instead of
        // expiring the old rows.
        tutorDao.updateAvailability(tutorId, Collections.singletonList(
                new WeeklyTimeRange(TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0))));

        final int stillThere = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM availability_rules WHERE availability_id = ?", Integer.class,
                oldAvailabilityId);
        assertEquals(1, stillThere);
    }

    @Test
    void updateAvailabilityMakesTheNewRangeCurrentlyAvailable() {
        // The old range stays current through today too (valid_until is set
        // to CURRENT_DATE, never a day the row's own valid_from could be
        // after — see EXPIRE_AVAILABILITY): the change takes effect without
        // ever violating the valid_until >= valid_from check. From tomorrow
        // on only the new range remains current; today, this only proves
        // the new one already is.
        tutorDao.createProfile(owner(), null, "Mi presentacion", true,
                (short) 60, EnumSet.of(Modality.VIRTUAL), null, null);
        tutorDao.createAvailability(tutorId, Collections.singletonList(
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 30))));

        tutorDao.updateAvailability(tutorId, Collections.singletonList(
                new WeeklyTimeRange(TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0))));

        final List<Short> currentWeekdays = jdbcTemplate.getJdbcOperations().queryForList(
                "SELECT weekday FROM availability_rules a WHERE a.tutor_id = ? AND "
                + TutorJdbcDao.CURRENT_AVAILABILITY,
                Short.class, tutorId);
        assertTrue(currentWeekdays.contains(TUESDAY));
    }

    @Test
    void searchIgnoraLosPerfilesNoPublicados() {
        final long visible = tutorWith("carla@example.com", "Carla Diaz", true, Modality.VIRTUAL, "en");
        tutorWith("borrador@example.com", "Borrador", false, Modality.VIRTUAL, "en");

        assertEquals(Collections.singletonList(visible), idsOf(tutorDao.search(criteria().build())));
        assertEquals(1, tutorDao.count(criteria().build()));
    }

    @Test
    void searchFiltraPorIdioma() {
        final long english = tutorWith("carla@example.com", "Carla Diaz", true, Modality.VIRTUAL, "en");
        tutorWith("bruno@example.com", "Bruno Lima", true, Modality.VIRTUAL, "pt");

        final TutorSearchCriteria criteria = criteria().language(Language.EN).build();

        assertEquals(Collections.singletonList(english), idsOf(tutorDao.search(criteria)));
        assertEquals(1, tutorDao.count(criteria));
    }

    @Test
    void searchFiltraPorNivelMinimoQueAlcanzaElTutor() {
        final long advanced = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(advanced, "Avanzado", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertLanguage(advanced, "en", "B2", "C2", "8000");

        final long beginner = insertUser("bruno@example.com", "Bruno Lima");
        insertProfile(beginner, "Principiantes", true, Modality.VIRTUAL, null, "2026-01-02 10:00:00");
        insertLanguage(beginner, "en", "A1", "B1", "5000");

        final TutorSearchCriteria criteria = criteria().minLevel(ProficiencyLevel.C1).build();

        assertEquals(Collections.singletonList(advanced), idsOf(tutorDao.search(criteria)));
    }

    @Test
    void searchFiltraPorModalidad() {
        tutorWith("carla@example.com", "Carla Diaz", true, Modality.VIRTUAL, "en");
        final long presencial = tutorWith("bruno@example.com", "Bruno Lima", true, Modality.PRESENCIAL, "en");

        final TutorSearchCriteria criteria = criteria().modalities(EnumSet.of(Modality.PRESENCIAL)).build();

        assertEquals(Collections.singletonList(presencial), idsOf(tutorDao.search(criteria)));
    }

    @Test
    void searchFiltraPorBarrio() {
        final long palermo = tutorInNeighborhood("carla@example.com", "Carla Diaz", PALERMO.getId());
        tutorInNeighborhood("bruno@example.com", "Bruno Lima", BELGRANO.getId());

        final TutorSearchCriteria criteria = criteria().neighborhoodId(PALERMO.getId()).build();

        assertEquals(Collections.singletonList(palermo), idsOf(tutorDao.search(criteria)));
        assertEquals(1, tutorDao.count(criteria));
    }

    @Test
    void searchDevuelveAlTutorVirtualQueNoTieneBarrio() {
        final long virtual = tutorWith("carla@example.com", "Carla Diaz", true, Modality.VIRTUAL, "en");

        final List<Tutor> found = tutorDao.search(criteria().build());

        assertEquals(Collections.singletonList(virtual), idsOf(found));
        assertNull(found.get(0).getNeighborhood());
    }

    @Test
    void searchFiltraPorModalidadIncluyeAlQueOfreceLasDos() {
        final long virtualYPresencial = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(virtualYPresencial, "Ambas", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertModality(virtualYPresencial, Modality.PRESENCIAL);
        insertLanguage(virtualYPresencial, "en", "A1", "C2", "8000");

        tutorWith("bruno@example.com", "Bruno Lima", true, Modality.VIRTUAL, "en");

        final TutorSearchCriteria criteria = criteria().modalities(EnumSet.of(Modality.PRESENCIAL)).build();

        assertEquals(Collections.singletonList(virtualYPresencial), idsOf(tutorDao.search(criteria)));
    }

    @Test
    void searchFiltraPorPrecioMaximo() {
        final long barato = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(barato, "Barata", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertLanguage(barato, "en", "A1", "B1", "5000");

        final long caro = insertUser("bruno@example.com", "Bruno Lima");
        insertProfile(caro, "Cara", true, Modality.VIRTUAL, null, "2026-01-02 10:00:00");
        insertLanguage(caro, "en", "A1", "B1", "12000");

        final TutorSearchCriteria criteria = criteria().maxHourlyRate(new BigDecimal("8000")).build();

        assertEquals(Collections.singletonList(barato), idsOf(tutorDao.search(criteria)));
        assertEquals(1, tutorDao.count(criteria));
    }

    @ParameterizedTest
    @CsvSource({ "carla, true", "conversacion, true", "CARLA, true", "aleman, false" })
    void searchBuscaElTextoEnNombreYPresentacion(final String query, final boolean matches) {
        final long id = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(id, "Clases de conversacion", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertLanguage(id, "en", "A1", "C2", "8000");

        final TutorSearchCriteria criteria = criteria().query(query).build();

        assertEquals(matches ? 1 : 0, tutorDao.search(criteria).size());
        assertEquals(matches ? 1 : 0, tutorDao.count(criteria));
    }

    @Test
    void searchQueryLanguageEncuentraPorIdiomaAunqueElTextoNoMatcheeNombreNiPresentacion() {
        final long habla = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(habla, "Clases de conversacion", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertLanguage(habla, "de", "A1", "C2", "8000");

        tutorWith("bruno@example.com", "Bruno Lima", true, Modality.VIRTUAL, "en");

        // "aleman" no esta ni en el nombre ni en la presentacion de Carla: lo
        // resuelve el OR por queryLanguage, no el LIKE de texto libre.
        final TutorSearchCriteria criteria = criteria().query("aleman").queryLanguage(Language.DE).build();

        assertEquals(Collections.singletonList(habla), idsOf(tutorDao.search(criteria)));
        assertEquals(1, tutorDao.count(criteria));
    }

    @Test
    void searchEscapaLosComodinesDelLike() {
        final long id = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(id, "Clases de conversacion", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertLanguage(id, "en", "A1", "C2", "8000");

        // Sin escapar, "%" traeria a todos los tutores.
        assertTrue(tutorDao.search(criteria().query("%").build()).isEmpty());
        assertTrue(tutorDao.search(criteria().query("carl_").build()).isEmpty());
    }

    @Test
    void searchFiltraPorDiaYFranjaDisponible() {
        final long manianaLunes = tutorWith("carla@example.com", "Carla Diaz", true, Modality.VIRTUAL, "en");
        insertAvailability(manianaLunes, MONDAY, "08:00:00", "11:00:00");

        final long nocheMartes = tutorWith("bruno@example.com", "Bruno Lima", true, Modality.VIRTUAL, "en");
        insertAvailability(nocheMartes, TUESDAY, "19:00:00", "22:00:00");

        assertEquals(Collections.singletonList(manianaLunes),
                idsOf(tutorDao.search(criteria().weekday(MONDAY).build())));
        assertEquals(Collections.singletonList(nocheMartes),
                idsOf(tutorDao.search(criteria().timeBand(TimeBand.EVENING).build())));
        assertTrue(tutorDao.search(criteria().weekday(MONDAY).timeBand(TimeBand.EVENING).build()).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({ "NEWEST, Bruno Lima", "NAME, Ana Torres", "PRICE, Bruno Lima" })
    void searchOrdenaPorElCampoPedido(final TutorSortField sortField, final String firstName) {
        final long carla = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(carla, "Primera", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertLanguage(carla, "en", "A1", "C2", "9000");

        final long bruno = insertUser("bruno@example.com", "Bruno Lima");
        insertProfile(bruno, "Segunda", true, Modality.VIRTUAL, null, "2026-03-01 10:00:00");
        insertLanguage(bruno, "en", "A1", "C2", "4000");

        final long ana = insertUser("ana.torres@example.com", "Ana Torres");
        insertProfile(ana, "Tercera", true, Modality.VIRTUAL, null, "2026-02-01 10:00:00");
        insertLanguage(ana, "en", "A1", "C2", "7000");

        final List<Tutor> found = tutorDao.search(criteria().sortField(sortField)
                .sortDirection(sortField.getDefaultDirection()).build());

        assertEquals(3, found.size());
        assertEquals(firstName, found.get(0).getUser().getName());
    }

    @Test
    void searchPaginaSinCortarTutoresPorSusIdiomas() {
        final long carla = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(carla, "Primera", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertLanguage(carla, "en", "B1", "C2", "9000");
        insertLanguage(carla, "de", "A1", "A2", "9000");

        final long bruno = insertUser("bruno@example.com", "Bruno Lima");
        insertProfile(bruno, "Segunda", true, Modality.VIRTUAL, null, "2026-03-01 10:00:00");
        insertLanguage(bruno, "en", "A1", "C2", "4000");

        final List<Tutor> firstPage = tutorDao.search(criteria().pageSize(1).page(1).build());
        final List<Tutor> secondPage = tutorDao.search(criteria().pageSize(1).page(2).build());

        // Un tutor con dos idiomas ocupa una sola posicion de la pagina, y viene
        // con sus dos idiomas cargados.
        assertEquals(Collections.singletonList(bruno), idsOf(firstPage));
        assertEquals(Collections.singletonList(carla), idsOf(secondPage));
        assertEquals(2, secondPage.get(0).getLanguages().size());
        assertEquals(2, tutorDao.count(criteria().build()));
    }

    @Test
    void searchTraeTodosLosIdiomasAunqueSeFiltrePorUno() {
        final long carla = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(carla, "Primera", true, Modality.VIRTUAL, null, "2026-01-01 10:00:00");
        insertLanguage(carla, "en", "B1", "C2", "9000");
        insertLanguage(carla, "de", "A1", "A2", "6000");

        final List<Tutor> found = tutorDao.search(criteria().language(Language.DE).build());

        assertEquals(1, found.size());
        assertEquals(2, found.get(0).getLanguages().size());
        // El precio de vidriera es el mas barato de los idiomas que ensena.
        assertEquals(0, new BigDecimal("6000").compareTo(found.get(0).getHourlyRate()));
    }

    @Test
    void findPublishedByIdTraeUsuarioIdiomasYDisponibilidad() {
        final long carla = insertUser("carla@example.com", "Carla Diaz");
        insertProfile(carla, "Clases de conversacion", true, Modality.PRESENCIAL, PALERMO.getId(), "2026-01-01 10:00:00");
        insertLanguage(carla, "en", "B1", "C2", "9000");
        insertAvailability(carla, MONDAY, "08:00:00", "11:00:00");

        final Tutor tutor = tutorDao.findPublishedById(carla).orElseThrow(AssertionError::new);

        assertEquals("Carla Diaz", tutor.getUser().getName());
        assertEquals("carla@example.com", tutor.getUser().getEmail());
        assertEquals(Collections.singleton(Modality.PRESENCIAL), tutor.getModalities());
        assertEquals(PALERMO, tutor.getNeighborhood());
        assertEquals("Palermo", tutor.getNeighborhood().getName());
        assertEquals(1, tutor.getLanguages().size());
        assertEquals(Language.EN, tutor.getLanguages().get(0).getLanguage());
        assertEquals(Collections.singletonList(
                        new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(11, 0))),
                tutor.getAvailability());
    }

    @Test
    void findPublishedByIdNoDevuelveBorradores() {
        final long borrador = tutorWith("borrador@example.com", "Borrador", false, Modality.VIRTUAL, "en");

        assertFalse(tutorDao.findPublishedById(borrador).isPresent());
    }

    // ---- helpers de setup, todos por SQL directo ------------------------

    private static TutorSearchCriteria.Builder criteria() {
        return TutorSearchCriteria.builder();
    }

    private static List<Long> idsOf(final List<Tutor> tutors) {
        return tutors.stream().map(Tutor::getId).collect(Collectors.toList());
    }

    private long tutorWith(final String email, final String name, final boolean published,
                           final Modality modality, final String languageCode) {
        final long id = insertUser(email, name);
        insertProfile(id, "Presentacion de " + name, published, modality, null, "2026-01-01 10:00:00");
        insertLanguage(id, languageCode, "A1", "C2", "8000");
        return id;
    }

    private long tutorInNeighborhood(final String email, final String name, final long neighborhoodId) {
        final long id = insertUser(email, name);
        insertProfile(id, "Presentacion de " + name, true, Modality.PRESENCIAL, neighborhoodId, "2026-01-01 10:00:00");
        insertLanguage(id, "en", "A1", "C2", "8000");
        return id;
    }

    private long insertUser(final String email, final String name) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, name, "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private void insertProfile(final long id, final String presentation, final boolean published,
                               final Modality modality, final Long neighborhoodId, final String createdAt) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, presentation, published, minutes_per_class, neighborhood_id, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)",
                id, presentation, published, 60, neighborhoodId, Timestamp.valueOf(createdAt));
        insertModality(id, modality);
    }

    private void insertModality(final long id, final Modality modality) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_modalities (tutor_id, modality) VALUES (?, ?)", id, modality.name());
    }

    private void insertLanguage(final long id, final String languageCode, final String minLevel,
                                final String maxLevel, final String hourlyRate) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency) "
                + "VALUES (?, ?, ?, ?, ?, ?)",
                id, languageCode, minLevel, maxLevel, new BigDecimal(hourlyRate), TutorLanguage.DEFAULT_CURRENCY);
    }

    private void insertAvailability(final long id, final short weekday, final String start, final String end) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO availability_rules (tutor_id, weekday, time_start, time_end) VALUES (?, ?, ?, ?)",
                id, weekday, Time.valueOf(start), Time.valueOf(end));
    }
}
