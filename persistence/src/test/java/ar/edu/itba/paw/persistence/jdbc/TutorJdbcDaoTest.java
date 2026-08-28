package ar.edu.itba.paw.persistence.jdbc;

import java.math.BigDecimal;
import java.sql.Time;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.LanguageOffer;
import ar.edu.itba.paw.model.Modality;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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

    @Autowired
    private TutorJdbcDao tutorDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long tutorId;

    @BeforeEach
    void insertOwningUser() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", EMAIL, NAME, "es");
        tutorId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, EMAIL);
    }

    @Test
    void createProfileGuardaElPerfilConSuModalidadYDireccion() {
        final Tutor tutor = tutorDao.createProfile(tutorId, "Titular", "Mi presentacion", true,
                (short) 60, Modality.PRESENCIAL, "Thames 1580, CABA", null);

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT headline, presentation, published, minutes_per_class, modality, address, profile_image_id "
                + "FROM tutor_profiles WHERE tutor_id = ?", tutorId);

        assertEquals(tutorId, tutor.getId());
        assertEquals("Titular", row.get("headline"));
        assertEquals("Mi presentacion", row.get("presentation"));
        assertEquals(Boolean.TRUE, row.get("published"));
        assertEquals(60, ((Number) row.get("minutes_per_class")).intValue());
        assertEquals("PRESENCIAL", row.get("modality"));
        assertEquals("Thames 1580, CABA", row.get("address"));
        assertNull(row.get("profile_image_id"));
    }

    @Test
    void createLanguagesInsertaTodosLosIdiomasEnUnSoloBatch() {
        tutorDao.createProfile(tutorId, null, "Mi presentacion", true,
                (short) 60, Modality.VIRTUAL, null, null);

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
        tutorDao.createProfile(tutorId, null, "Mi presentacion", true,
                (short) 60, Modality.VIRTUAL, null, null);

        tutorDao.createAvailability(tutorId, Collections.singletonList(
                new WeeklyTimeRange(MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 30))));

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT weekday, time_start, time_end FROM availability_rules WHERE tutor_id = ?", tutorId);

        assertEquals(MONDAY, ((Number) row.get("weekday")).shortValue());
        assertEquals(Time.valueOf(LocalTime.of(8, 0)), row.get("time_start"));
        assertEquals(Time.valueOf(LocalTime.of(9, 30)), row.get("time_end"));
    }
}
