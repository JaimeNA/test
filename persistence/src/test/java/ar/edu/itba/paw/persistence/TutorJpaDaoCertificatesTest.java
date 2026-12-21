package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.PendingCertificateDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Certificates waiting for the admin review. Setup and verification go through
 * raw SQL; every test makes one call to the DAO.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class TutorJpaDaoCertificatesTest {

    private static final OffsetDateTime CREATED_AT = OffsetDateTime.of(2026, 1, 1, 10, 0, 0, 0, ZoneOffset.UTC);

    @Autowired
    private TutorJpaDao tutorDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    @Test
    void findPendingCertificatesReturnsOnlyUnverifiedLanguagesWithCertificate() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        final long pending = insertLanguage(tutor, "en", insertCertificate(), false);
        insertLanguage(tutor, "de", insertCertificate(), true);
        insertLanguage(tutor, "fr", null, false);

        // Act
        final PageDTO<PendingCertificateDTO> page = tutorDao.findPendingCertificates(1, 10);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals(1, page.getTotalItems());
        assertEquals(pending, page.getItems().get(0).getLanguage().getId());
    }

    @Test
    void findPendingCertificatesIncludesPausedTutors() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", false);
        insertLanguage(tutor, "en", insertCertificate(), false);

        // Act
        final PageDTO<PendingCertificateDTO> page = tutorDao.findPendingCertificates(1, 10);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals(tutor, page.getItems().get(0).getTutor().getId());
    }

    @Test
    void findPendingCertificatesOrdersOldestCertificateFirst() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        insertCertificateWithId(30);
        insertCertificateWithId(10);
        insertCertificateWithId(20);
        insertLanguage(tutor, "en", 30L, false);
        insertLanguage(tutor, "de", 10L, false);
        insertLanguage(tutor, "fr", 20L, false);

        // Act
        final PageDTO<PendingCertificateDTO> page = tutorDao.findPendingCertificates(1, 10);

        // Assert
        final List<Long> certificateIds = page.getItems().stream()
                .map(item -> item.getLanguage().getCertificateId())
                .collect(Collectors.toList());
        assertEquals(List.of(10L, 20L, 30L), certificateIds);
    }

    @Test
    void findPendingCertificatesPaginates() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        final String[] codes = { "en", "de", "fr", "it", "pt" };
        final long[] languageIds = new long[codes.length];
        for (int i = 0; i < codes.length; i++) {
            languageIds[i] = insertLanguage(tutor, codes[i], insertCertificate(), false);
        }

        // Act
        final PageDTO<PendingCertificateDTO> page = tutorDao.findPendingCertificates(2, 2);

        // Assert
        final List<Long> ids = page.getItems().stream()
                .map(item -> item.getLanguage().getId())
                .collect(Collectors.toList());
        assertEquals(List.of(languageIds[2], languageIds[3]), ids);
        assertEquals(5, page.getTotalItems());
    }

    @Test
    void findPendingCertificatesLoadsTutorWithUser() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        insertLanguage(tutor, "en", insertCertificate(), false);

        // Act
        final PageDTO<PendingCertificateDTO> page = tutorDao.findPendingCertificates(1, 10);

        // Assert
        assertEquals("Ana Perez", page.getItems().get(0).getTutor().getUser().getName());
    }

    @Test
    void countPendingCertificatesCountsTheSameRows() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        insertLanguage(tutor, "en", insertCertificate(), false);
        insertLanguage(tutor, "de", insertCertificate(), true);
        insertLanguage(tutor, "fr", null, false);

        // Act
        final int count = tutorDao.countPendingCertificates();

        // Assert
        assertEquals(1, count);
    }

    @Test
    void findLanguageByIdForUpdateReturnsTheLanguage() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        final long languageId = insertLanguage(tutor, "en", insertCertificate(), false);

        // Act
        final Optional<TutorLanguage> language = tutorDao.findLanguageByIdForUpdate(languageId);

        // Assert
        assertTrue(language.isPresent());
        assertEquals(languageId, language.get().getId());
    }

    /** Already loaded before the lock (as when the service found it first): the lock rereads it. */
    @Test
    void findLanguageByIdForUpdateRereadsALanguageAlreadyLoaded() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        final long languageId = insertLanguage(tutor, "en", insertCertificate(), false);
        em.find(TutorLanguage.class, languageId);
        final long replacement = insertCertificate();
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE tutor_languages SET certificate_id = ? WHERE tutor_language_id = ?", replacement, languageId);

        // Act
        final Optional<TutorLanguage> language = tutorDao.findLanguageByIdForUpdate(languageId);

        // Assert
        assertTrue(language.isPresent());
        assertEquals(replacement, language.get().getCertificateId());
    }

    @Test
    void findLanguageByCertificateIdReturnsTheLanguageItBacks() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        insertLanguage(tutor, "de", insertCertificate(), false);
        final long certificateId = insertCertificate();
        final long languageId = insertLanguage(tutor, "en", certificateId, false);

        // Act
        final Optional<TutorLanguage> language = tutorDao.findLanguageByCertificateId(certificateId);

        // Assert
        assertTrue(language.isPresent());
        assertEquals(languageId, language.get().getId());
    }

    @Test
    void findLanguageByCertificateIdIsEmptyForACertificateNoLanguageHolds() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        insertLanguage(tutor, "en", insertCertificate(), false);
        final long detached = insertCertificate();

        // Act
        final Optional<TutorLanguage> language = tutorDao.findLanguageByCertificateId(detached);

        // Assert
        assertFalse(language.isPresent());
    }

    @Test
    void verifyCertificateMarksTheRowVerified() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        final long languageId = insertLanguage(tutor, "en", insertCertificate(), false);
        final TutorLanguage language = em.find(TutorLanguage.class, languageId);

        // Act
        tutorDao.verifyCertificate(language);

        // Assert
        em.flush();
        final Boolean verified = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT certificate_verified FROM tutor_languages WHERE tutor_language_id = ?",
                Boolean.class, languageId);
        assertTrue(verified);
    }

    @Test
    void removeCertificateClearsReferenceAndVerifiedFlag() {
        // Arrange
        final long tutor = insertTutor("ana@example.com", "Ana Perez", true);
        final long languageId = insertLanguage(tutor, "en", insertCertificate(), true);
        final TutorLanguage language = em.find(TutorLanguage.class, languageId);

        // Act
        tutorDao.removeCertificate(language);

        // Assert
        em.flush();
        final Long certificateId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT certificate_id FROM tutor_languages WHERE tutor_language_id = ?", Long.class, languageId);
        final Boolean verified = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT certificate_verified FROM tutor_languages WHERE tutor_language_id = ?",
                Boolean.class, languageId);
        assertNull(certificateId);
        assertFalse(verified);
    }

    private long insertTutor(final String email, final String name, final boolean published) {
        jdbcTemplate.getJdbcOperations().update("INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, name, "es");
        final long id = jdbcTemplate.getJdbcOperations().queryForObject("SELECT user_id FROM users WHERE email = ?", Long.class, email);
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, presentation, published, minutes_per_class, "
                        + "min_advance_days, max_advance_days, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                id, "Presentation", published, 60, 1, 30, Timestamp.from(CREATED_AT.toInstant()));
        jdbcTemplate.getJdbcOperations().update("INSERT INTO tutor_modalities (tutor_id, modality) VALUES (?, ?)", id, "VIRTUAL");
        return id;
    }

    private long insertCertificate() {
        final byte[] bytes = { 0x25, 0x50, 0x44, 0x46, 0x2D };
        jdbcTemplate.getJdbcOperations().update("INSERT INTO certificates (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                "application/pdf", bytes.length, bytes);
        return jdbcTemplate.getJdbcOperations().queryForObject("SELECT MAX(certificate_id) FROM certificates", Long.class);
    }

    private void insertCertificateWithId(final long certificateId) {
        final byte[] bytes = { 0x25, 0x50, 0x44, 0x46, 0x2D };
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO certificates (certificate_id, content_type, size_bytes, bytes) VALUES (?, ?, ?, ?)",
                certificateId, "application/pdf", bytes.length, bytes);
    }

    private long insertLanguage(final long tutorId, final String code, final Long certificateId,
            final boolean verified) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency, "
                        + "certificate_id, certificate_verified) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                tutorId, code, "A1", "C2", new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY,
                certificateId, verified);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT tutor_language_id FROM tutor_languages WHERE tutor_id = ? AND language_code = ?",
                Long.class, tutorId, code);
    }
}
