package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationWithCounterpart;
import ar.edu.itba.paw.persistence.config.TestPersistenceConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and assertions go through raw SQL: a test has a single reason to fail,
 * so the DAO under test is never used to build or verify its own fixture.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class ReservationJdbcDaoTest {

    private static final String CURRENCY = "ARS";
    private static final BigDecimal PRICE = new BigDecimal("8000.00");

    @Autowired
    private ReservationJdbcDao reservationDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    private long tutorId;
    private long studentId;

    @BeforeEach
    void insertParticipants() {
        tutorId = insertUser("tutor@example.com", "Bruno Diaz");
        studentId = insertUser("student@example.com", "Ana Perez");
        insertTutorProfile(tutorId);
    }

    @Test
    void createInsertsAPendingReservation() {
        final Reservation reservation = reservationDao.create(
                tutorId, studentId, Language.EN, null,
                utc(10, 0), utc(11, 0), PRICE, CURRENCY);

        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT tutor_id, student_id, language_code, state, price, currency "
                + "FROM reservations WHERE reservation_id = ?", reservation.getReservationId());

        assertEquals(tutorId, ((Number) row.get("tutor_id")).longValue());
        assertEquals(studentId, ((Number) row.get("student_id")).longValue());
        assertEquals("en", row.get("language_code"));
        assertEquals("PENDING", row.get("state"));
        assertEquals(0, PRICE.compareTo((BigDecimal) row.get("price")));
        assertEquals(CURRENCY, ((String) row.get("currency")).trim());
    }

    @Test
    void hasOverlappingReservationIsTrueForAnActiveOverlap() {
        insertReservation(utc(10, 0), utc(11, 0), "PENDING");

        assertTrue(reservationDao.hasOverlappingReservation(tutorId, utc(10, 30), utc(11, 30)));
    }

    @Test
    void hasOverlappingReservationIgnoresCancelledReservations() {
        insertReservation(utc(10, 0), utc(11, 0), "CANCELLED");

        assertFalse(reservationDao.hasOverlappingReservation(tutorId, utc(10, 30), utc(11, 30)));
    }

    @Test
    void hasOverlappingReservationTreatsBackToBackSpansAsFree() {
        insertReservation(utc(10, 0), utc(11, 0), "PENDING");

        assertFalse(reservationDao.hasOverlappingReservation(tutorId, utc(11, 0), utc(12, 0)));
    }

    @Test
    void lockForBookingDoesNotBlockASingleCaller() {
        reservationDao.lockForBooking(tutorId);

        final Reservation reservation = reservationDao.create(
                tutorId, studentId, Language.EN, null,
                utc(10, 0), utc(11, 0), PRICE, CURRENCY);

        final Integer count = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM reservations WHERE reservation_id = ?", Integer.class,
                reservation.getReservationId());
        assertEquals(1, count);
    }

    @Test
    void lockForBookingToleratesAnUnknownTutor() {
        reservationDao.lockForBooking(999_999L);

        final List<Reservation> active = reservationDao.findActiveByTutorIdBetween(
                999_999L, utc(0, 0), utc(0, 0).plusDays(7));
        assertTrue(active.isEmpty());
    }

    /**
     * The window is what the booking grid shows: a class outside those days
     * must not paint them busy, and one that merely touches them must.
     */
    @Test
    void findActiveByTutorIdBetweenKeepsOnlyTheReservationsTouchingTheWindow() {
        insertReservation(utc(10, 0), utc(11, 0), "PENDING");                          // inside
        insertReservation(utc(10, 0).plusDays(7), utc(11, 0).plusDays(7), "CONFIRMED"); // a week later
        insertReservation(utc(23, 0).minusDays(1), utc(1, 0), "CONFIRMED");            // straddles the start
        insertReservation(utc(12, 0), utc(13, 0), "CANCELLED");                         // inside but cancelled

        final List<Reservation> active = reservationDao.findActiveByTutorIdBetween(
                tutorId, utc(0, 0), utc(0, 0).plusDays(7));

        assertEquals(2, active.size());
        assertEquals(utc(23, 0).minusDays(1).toInstant(), active.get(0).getTimeStart().toInstant());
        assertEquals(utc(10, 0).toInstant(), active.get(1).getTimeStart().toInstant());
    }

    @Test
    void findActiveByTutorIdBetweenTreatsAReservationEndingAtTheWindowStartAsOutside() {
        insertReservation(utc(23, 0).minusDays(1), utc(0, 0), "PENDING");

        final List<Reservation> active = reservationDao.findActiveByTutorIdBetween(
                tutorId, utc(0, 0), utc(0, 0).plusDays(7));

        assertTrue(active.isEmpty());
    }

    @Test
    void findByStudentIdWithTutorNameJoinsTheTutorsName() {
        insertReservation(utc(10, 0), utc(11, 0), "PENDING");

        final List<ReservationWithCounterpart> rows = reservationDao.findByStudentIdWithTutorName(studentId, 1, 1);

        assertEquals(1, rows.size());
        assertEquals("Bruno Diaz", rows.get(0).getCounterpartName());
        assertEquals(studentId, rows.get(0).getReservation().getStudentId());
    }

    @Test
    void findByTutorIdWithStudentNameJoinsTheStudentsName() {
        insertReservation(utc(10, 0), utc(11, 0), "PENDING");

        final List<ReservationWithCounterpart> rows = reservationDao.findByTutorIdWithStudentName(tutorId, 1, 1);

        assertEquals(1, rows.size());
        assertEquals("Ana Perez", rows.get(0).getCounterpartName());
        assertEquals(tutorId, rows.get(0).getReservation().getTutorId());
    }

    /** Cancelling deletes the row outright: no CANCELLED state is ever persisted. */
    @Test
    void deleteRemovesTheRow() {
        insertReservation(utc(10, 0), utc(11, 0), "PENDING");
        final long reservationId = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT reservation_id FROM reservations WHERE tutor_id = ?", Long.class, tutorId);

        reservationDao.delete(reservationId);

        final Integer count = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM reservations WHERE reservation_id = ?", Integer.class, reservationId);
        assertEquals(0, count);
    }

    // --- fixture helpers (raw SQL only) ---

    private long insertUser(final String email, final String name) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO users (email, name, locale) VALUES (?, ?, ?)", email, name, "es");
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, email);
    }

    private void insertTutorProfile(final long id) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_profiles (tutor_id, published, minutes_per_class) VALUES (?, TRUE, 60)", id);
    }

    private void insertReservation(final OffsetDateTime start, final OffsetDateTime end, final String state) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reservations (tutor_id, student_id, language_code, time_start, time_end, state, price, currency) "
                + "VALUES (?, ?, 'en', ?, ?, ?, ?, ?)",
                tutorId, studentId, Timestamp.from(start.toInstant()), Timestamp.from(end.toInstant()),
                state, PRICE, CURRENCY);
    }

    private static OffsetDateTime utc(final int hour, final int minute) {
        return OffsetDateTime.of(2026, 9, 7, hour, minute, 0, 0, ZoneOffset.UTC);
    }
}
