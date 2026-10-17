package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Certificate;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.dto.FileContentDTO;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class CertificateJpaDaoTest {

    private static final byte[] BYTES = new byte[] {0x25, 0x50, 0x44, 0x46, 0x2D};
    private static final String CONTENT_TYPE = "application/pdf";

    @Autowired
    private CertificateJpaDao certificateDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    @Test
    void createPersistsTheCertificateAndReturnsIt() {
        // Arrange
        final FileContentDTO content = new FileContentDTO(BYTES, CONTENT_TYPE);

        // Act
        final Certificate created = certificateDao.create(content);

        // Assert
        em.flush();
        assertTrue(created.getCertificateId() > 0);
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "certificates",
                "certificate_id = " + created.getCertificateId()
                        + " AND content_type = '" + CONTENT_TYPE + "'"
                        + " AND size_bytes = " + BYTES.length));
        final byte[] storedBytes = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT bytes FROM certificates WHERE certificate_id = ?", byte[].class,
                created.getCertificateId());
        assertArrayEquals(BYTES, storedBytes);
    }

    @Test
    void findByIdReturnsTheCertificateWhenItExists() {
        // Arrange
        final long certificateId = insertCertificate();

        // Act
        final Optional<Certificate> found = certificateDao.findById(certificateId);

        // Assert
        assertTrue(found.isPresent());
        assertArrayEquals(BYTES, found.get().getBytes());
        assertEquals(CONTENT_TYPE, found.get().getContentType());
        assertEquals(BYTES.length, found.get().getSizeBytes());
    }

    @Test
    void findByIdReturnsEmptyWhenItDoesNotExist() {
        // Arrange: an id strictly greater than any existing row
        final long nonExistentId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COALESCE(MAX(certificate_id), 0) + 1 FROM certificates", Long.class);

        // Act
        final Optional<Certificate> found = certificateDao.findById(nonExistentId);

        // Assert
        assertTrue(found.isEmpty());
    }

    @Test
    void deleteAllDeletesOnlyTheGivenCertificates() {
        // Arrange
        final long first = insertCertificate();
        final long second = insertCertificate();
        final long kept = insertCertificate();

        // Act
        certificateDao.deleteAll(Arrays.asList(first, second));

        // Assert
        em.flush();
        assertEquals(1, JdbcTestUtils.countRowsInTable(jdbcTemplate.getJdbcTemplate(), "certificates"));
        assertEquals(1, JdbcTestUtils.countRowsInTableWhere(jdbcTemplate.getJdbcTemplate(), "certificates",
                "certificate_id = " + kept));
    }

    @Test
    void deleteAllWithNoIdsDeletesNothing() {
        // Arrange
        insertCertificate();

        // Act
        certificateDao.deleteAll(Collections.emptyList());

        // Assert
        em.flush();
        assertEquals(1, JdbcTestUtils.countRowsInTable(jdbcTemplate.getJdbcTemplate(), "certificates"));
    }

    /** ON DELETE SET NULL: the language stays offered, without a dangling reference. */
    @Test
    void deleteAllLeavesTheLanguageThatReferencedItWithoutCertificate() {
        // Arrange
        final long certificateId = insertCertificate();
        final long tutorLanguageId = insertTutorLanguageWithCertificate(certificateId);

        // Act
        certificateDao.deleteAll(Collections.singletonList(certificateId));

        // Assert
        em.flush();
        final Long reference = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT certificate_id FROM tutor_languages WHERE tutor_language_id = ?", Long.class,
                tutorLanguageId);
        assertNull(reference);
    }

    private long insertCertificate() {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO certificates (content_type, size_bytes, bytes) VALUES (?, ?, ?)",
                CONTENT_TYPE, BYTES.length, BYTES);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(certificate_id) FROM certificates", Long.class);
    }

    private long insertTutorLanguageWithCertificate(final long certificateId) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", "ana@example.com", "Ana", "es");
        final long userId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, "ana@example.com");
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, presentation, published, minutes_per_class) "
                        + "VALUES (?, ?, ?, ?)", userId, "Hi", true, 60);
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, "
                        + "currency, certificate_id) VALUES (?, ?, ?, ?, ?, ?, ?)",
                userId, "en", "A1", "C2", new BigDecimal("7000"), TutorLanguage.DEFAULT_CURRENCY, certificateId);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT tutor_language_id FROM tutor_languages WHERE tutor_id = ?", Long.class, userId);
    }
}
