package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.PersistenceUnitUtil;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReservationSearchCriteriaDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setup and verification go through raw SQL: every test makes exactly one
 * call to the DAO, the one its name promises.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class ReservationJpaDaoTest {

    private static final String CURRENCY = "ARS";
    private static final BigDecimal PRICE = new BigDecimal("8000.00");
    private static final String PENDING = "PENDING";
    private static final String CONFIRMED = "CONFIRMED";

    @Autowired
    private ReservationJpaDao reservationDao;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager em;

    private long tutorId;
    private long studentId;
    private Tutor tutor;
    private User student;
    private User tutorUser;

    @BeforeEach
    void insertParticipants() {
        tutorId = insertUser("tutor@example.com", "Bruno Diaz");
        studentId = insertUser("student@example.com", "Ana Perez");
        insertTutorProfile(tutorId);
        tutor = em.find(Tutor.class, tutorId);
        student = em.find(User.class, studentId);
        tutorUser = em.find(User.class, tutorId);
    }

    @Test
    void createInsertsAPendingReservation() {
        // Arrange
        final OffsetDateTime start = utc(10, 0);
        final OffsetDateTime end = utc(11, 0);

        // Act
        final Reservation reservation = reservationDao.create(
                tutor, student, Language.EN, start, end, PRICE, CURRENCY);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT tutor_id, student_id, language_code, state, price, currency "
                        + "FROM reservations WHERE reservation_id = ?", reservation.getReservationId());
        assertEquals(tutorId, ((Number) row.get("tutor_id")).longValue());
        assertEquals(studentId, ((Number) row.get("student_id")).longValue());
        assertEquals("en", row.get("language_code"));
        assertEquals(PENDING, row.get("state"));
        assertEquals(0, PRICE.compareTo((BigDecimal) row.get("price")));
        assertEquals(CURRENCY, row.get("currency"));
    }

    @Test
    void findByIdMapsEveryColumn() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);

        // Act
        final Optional<Reservation> found = reservationDao.findById(reservationId);

        // Assert
        final Reservation reservation = found.orElseThrow(AssertionError::new);
        assertEquals(reservationId, reservation.getReservationId());
        assertEquals(tutorId, reservation.getTutor().getId());
        assertEquals(studentId, reservation.getStudent().getUserId());
        assertEquals(Language.EN, reservation.getLanguage());
        assertEquals(utc(10, 0).toInstant(), reservation.getTimeStart().toInstant());
        assertEquals(utc(11, 0).toInstant(), reservation.getTimeEnd().toInstant());
        assertEquals(ReservationState.CONFIRMED, reservation.getState());
        assertEquals(0, PRICE.compareTo(reservation.getPrice()));
        assertEquals(CURRENCY, reservation.getCurrency());
    }

    @Test
    void findByIdIsEmptyForAnUnknownId() {
        // Arrange
        final long unknownId = 999_999L;

        // Act
        final Optional<Reservation> found = reservationDao.findById(unknownId);

        // Assert
        assertTrue(found.isEmpty());
    }

    @Test
    void hasOverlappingReservationIsTrueForAnActiveOverlap() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final boolean overlapping = reservationDao.hasOverlappingReservation(tutor, utc(10, 30), utc(11, 30));

        // Assert
        assertTrue(overlapping);
    }

    @Test
    void hasOverlappingReservationTreatsBackToBackSpansAsFree() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final boolean overlapping = reservationDao.hasOverlappingReservation(tutor, utc(11, 0), utc(12, 0));

        // Assert
        assertFalse(overlapping);
    }

    /**
     * The window is what the booking grid shows: a class outside those days
     * must not paint them busy, and one that merely touches them must.
     */
    @Test
    void findActiveByTutorBetweenKeepsOnlyTheReservationsTouchingTheWindow() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);                          // inside
        insertReservation(tutorId, studentId, utc(10, 0).plusDays(7), utc(11, 0).plusDays(7), CONFIRMED); // a week later
        insertReservation(tutorId, studentId, utc(23, 0).minusDays(1), utc(1, 0), CONFIRMED);            // straddles the start

        // Act
        final PageDTO<Reservation> active = reservationDao.findActiveByTutorBetween(
                tutor, utc(0, 0), utc(0, 0).plusDays(7), 1, 10);

        // Assert
        assertEquals(2, active.getItems().size());
        assertEquals(2, active.getTotalItems());
        assertEquals(utc(23, 0).minusDays(1).toInstant(), active.getItems().get(0).getTimeStart().toInstant());
        assertEquals(utc(10, 0).toInstant(), active.getItems().get(1).getTimeStart().toInstant());
    }

    @Test
    void findActiveByTutorBetweenTreatsAReservationEndingAtTheWindowStartAsOutside() {
        // Arrange
        insertReservation(tutorId, studentId, utc(23, 0).minusDays(1), utc(0, 0), PENDING);

        // Act
        final PageDTO<Reservation> active = reservationDao.findActiveByTutorBetween(
                tutor, utc(0, 0), utc(0, 0).plusDays(7), 1, 10);

        // Assert
        assertTrue(active.getItems().isEmpty());
        assertEquals(0, active.getTotalItems());
    }

    @Test
    void findActiveByTutorBetweenPageTwoSkipsTheEarliestReservation() {
        // Arrange
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);
        final long middle = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING);

        // Act
        final PageDTO<Reservation> page2 = reservationDao.findActiveByTutorBetween(
                tutor, utc(0, 0), utc(0, 0).plusDays(7), 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(3, page2.getTotalItems());
        assertEquals(middle, page2.getItems().get(0).getReservationId());
    }

    @Test
    void findActiveByTutorBetweenBreaksTimeStartTiesByIdAscending() {
        // Arrange
        final long lowerId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long higherId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page2 = reservationDao.findActiveByTutorBetween(
                tutor, utc(0, 0), utc(0, 0).plusDays(7), 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(higherId, page2.getItems().get(0).getReservationId());
        assertTrue(higherId > lowerId);
    }

    @Test
    void findActiveByTutorFromReturnsActiveReservationsEndingAfterFromDate() {
        // Arrange
        final long otherTutorId = insertUser("other-tutor-from@example.com", "Other Tutor From");
        insertTutorProfile(otherTutorId);
        insertReservation(otherTutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), CONFIRMED);
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), CONFIRMED);

        // Act
        final PageDTO<Reservation> active = reservationDao.findActiveByTutorFrom(tutor, utc(9, 30), 1, 10);

        // Assert
        assertEquals(2, active.getItems().size());
        assertEquals(2, active.getTotalItems());
        assertEquals(utc(10, 0).toInstant(), active.getItems().get(0).getTimeStart().toInstant());
        assertEquals(tutorId, active.getItems().get(0).getTutor().getId());
        assertEquals(utc(14, 0).toInstant(), active.getItems().get(1).getTimeStart().toInstant());
        assertEquals(tutorId, active.getItems().get(1).getTutor().getId());
    }

    @Test
    void findByStudentJoinsTheTutorsName() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.findByStudent(student, 1, 1);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals("Bruno Diaz", page.getItems().get(0).getTutor().getUser().getName());
        assertEquals("tutor@example.com", page.getItems().get(0).getTutor().getUser().getEmail());
        assertEquals(studentId, page.getItems().get(0).getStudent().getUserId());
    }

    @Test
    void findByTutorJoinsTheStudentsName() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.findByTutor(tutorUser, 1, 1, null);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals("Ana Perez", page.getItems().get(0).getStudent().getName());
        assertEquals("student@example.com", page.getItems().get(0).getStudent().getEmail());
        assertEquals(tutorId, page.getItems().get(0).getTutor().getId());
    }

    @Test
    void findByTutorLoadsTheLevelTheStudentHasInTheClassLanguage() {
        // Arrange
        insertStudentLanguage(studentId, "en", "B1");
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        em.flush();
        em.clear();

        // Act
        final PageDTO<Reservation> page = reservationDao.findByTutor(tutorUser, 1, 10, null);

        // Assert
        em.clear(); // detach, so lazy loading cannot mask a missing fetch
        assertEquals(Optional.of(ProficiencyLevel.B1),
                page.getItems().get(0).getStudent().findLevel(Language.EN));
    }

    @Test
    void findByTutorLoadsNoLevelWhenTheStudentDoesNotStudyTheClassLanguage() {
        // Arrange
        insertStudentLanguage(studentId, "fr", "A2");
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        em.flush();
        em.clear();

        // Act
        final PageDTO<Reservation> page = reservationDao.findByTutor(tutorUser, 1, 10, null);

        // Assert
        em.clear(); // detach, so lazy loading cannot mask a missing fetch
        assertTrue(page.getItems().get(0).getStudent().findLevel(Language.EN).isEmpty());
    }

    @Test
    void findByStudentLoadsTheTutorWithItsUserAndTheLevelsItTeaches() {
        // Arrange
        insertTutorLanguage(tutorId, "en", "A1", "B2");
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        em.flush();
        em.clear();

        // Act
        final PageDTO<Reservation> page = reservationDao.findByStudent(student, 1, 10);

        // Assert
        em.clear(); // detach, so lazy loading cannot mask a missing fetch
        final Tutor loaded = page.getItems().get(0).getTutor();
        assertEquals("Bruno Diaz", loaded.getUser().getName());
        final TutorLanguage offered = loaded.findLanguage(Language.EN).orElseThrow(AssertionError::new);
        assertEquals(ProficiencyLevel.A1, offered.getMinLevel());
        assertEquals(ProficiencyLevel.B2, offered.getMaxLevel());
    }

    @Test
    void findByTutorReturnsOneItemPerReservationWhenTheStudentStudiesSeveralLanguages() {
        // Arrange
        insertStudentLanguage(studentId, "en", "B1");
        insertStudentLanguage(studentId, "fr", "A2");
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(12, 0), utc(13, 0), PENDING);

        em.flush();
        em.clear();

        // Act
        final PageDTO<Reservation> page = reservationDao.findByTutor(tutorUser, 1, 10, null);

        // Assert
        assertEquals(2, page.getItems().size());
        assertEquals(2, page.getTotalItems());
    }

    @Test
    void findByStudentReturnsOneItemPerReservationWhenTheTutorOffersSeveralLanguages() {
        // Arrange
        insertTutorLanguage(tutorId, "en", "A1", "B2");
        insertTutorLanguage(tutorId, "fr", "A1", "B1");
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(12, 0), utc(13, 0), PENDING);

        em.flush();
        em.clear();

        // Act
        final PageDTO<Reservation> page = reservationDao.findByStudent(student, 1, 10);

        // Assert
        assertEquals(2, page.getItems().size());
        assertEquals(2, page.getTotalItems());
    }

    @Test
    void findByTutorOnlyReturnsTheFilteredState() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long confirmed = insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), CONFIRMED);

        // Act
        final PageDTO<Reservation> page = reservationDao.findByTutor(tutorUser, 1, 10, ReservationState.CONFIRMED);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals(confirmed, page.getItems().get(0).getReservationId());
    }

    @Test
    void countPendingByTutorAndStudentCountsOnlyThatPairsPendingRows() {
        // Arrange
        final long otherStudentId = insertUser("other-student@example.com", "Other Student");
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING);
        insertReservation(tutorId, studentId, utc(16, 0), utc(17, 0), CONFIRMED);
        insertReservation(tutorId, otherStudentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final int count = reservationDao.countPendingByTutorAndStudent(tutor, student);

        // Assert
        assertEquals(2, count);
    }

    @Test
    void expireStalePendingReservationsDeletesOnlyOldPendingRows() {
        // Arrange
        final OffsetDateTime cutoff = OffsetDateTime.now().minusHours(48);
        final long stalePending = insertReservationCreatedAt(
                tutorId, studentId, utc(10, 0), utc(11, 0), PENDING, cutoff.minusHours(1));
        final long freshPending = insertReservationCreatedAt(
                tutorId, studentId, utc(14, 0), utc(15, 0), PENDING, cutoff.plusHours(1));
        final long staleConfirmed = insertReservationCreatedAt(
                tutorId, studentId, utc(16, 0), utc(17, 0), CONFIRMED, cutoff.minusHours(1));

        // Act
        final int expired = reservationDao.expireStalePendingReservations(cutoff);

        // Assert
        assertEquals(1, expired);
        assertEquals(0, countReservations(stalePending));
        assertEquals(1, countReservations(freshPending));
        assertEquals(1, countReservations(staleConfirmed));
    }

    /** Nothing exercised the OFFSET before this test: page 1 and page 2 with pageSize 1 must not return the same row. */
    @Test
    void findByStudentPageTwoSkipsTheNewestReservation() {
        // Arrange
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);
        final long middle = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING); // newest, page 1

        // Act
        final PageDTO<Reservation> page2 = reservationDao.findByStudent(student, 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(middle, page2.getItems().get(0).getReservationId());
    }

    @Test
    void findByTutorPageTwoSkipsTheNewestReservation() {
        // Arrange
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);
        final long middle = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING); // newest, page 1

        // Act
        final PageDTO<Reservation> page2 = reservationDao.findByTutor(tutorUser, 2, 1, null);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(middle, page2.getItems().get(0).getReservationId());
    }

    /** Two reservations tied on time_start must break the tie by id, or a page can skip or repeat a row. */
    @Test
    void findByStudentBreaksTimeStartTiesByIdDescending() {
        // Arrange
        final long lowerId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long higherId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page2 = reservationDao.findByStudent(student, 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(lowerId, page2.getItems().get(0).getReservationId());
        assertTrue(higherId > lowerId);
    }

    /** Mirror of the student-side tiebreaker test, for the tutor-side listing. */
    @Test
    void findByTutorBreaksTimeStartTiesByIdDescending() {
        // Arrange
        final long lowerId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long higherId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page2 = reservationDao.findByTutor(tutorUser, 2, 1, null);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(lowerId, page2.getItems().get(0).getReservationId());
        assertTrue(higherId > lowerId);
    }

    @Test
    void confirmChangesTheStateToConfirmedAndReportsOneRowAffected() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final Reservation reservation = em.find(Reservation.class, reservationId);

        // Act
        final int affected = reservationDao.confirm(reservation);

        // Assert
        assertEquals(1, affected);
        final String state = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT state FROM reservations WHERE reservation_id = ?", String.class, reservationId);
        assertEquals(CONFIRMED, state);
    }

    /**
     * A concurrent actor (the tutor cancelling, or the stale-PENDING sweep)
     * can remove or change the row between the service's read and this
     * write: the WHERE clause has to re-check the state itself, not trust
     * what the caller read earlier, or a confirm on a row that is no longer
     * PENDING would silently affect zero rows while the caller still thinks
     * it succeeded.
     */
    @Test
    void confirmReportsZeroRowsWhenTheReservationIsNoLongerPending() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        final Reservation reservation = em.find(Reservation.class, reservationId);

        // Act
        final int affected = reservationDao.confirm(reservation);

        // Assert
        assertEquals(0, affected);
    }


    @Test
    void updateClassInfoStoresTheTextOnTheReservation() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        final Reservation reservation = em.find(Reservation.class, reservationId);
        final String info = "https://meet.google.com/abc-defg-hij";

        // Act
        reservationDao.updateClassInfo(reservation, info);

        // Assert
        em.flush();
        final String stored = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT class_info FROM reservations WHERE reservation_id = ?", String.class, reservationId);
        assertEquals(info, stored);
    }

    /** Cancelling deletes the row outright: there is no cancelled state to write. */
    @Test
    void deleteRemovesTheRow() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final Reservation reservation = em.find(Reservation.class, reservationId);

        // Act
        reservationDao.delete(reservation);

        // Assert
        assertEquals(0, countReservations(reservationId));
    }

    @Test
    void deleteAllRemovesEveryGivenReservationAndNoOther() {
        // Arrange
        final long first = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long second = insertReservation(tutorId, studentId, utc(12, 0), utc(13, 0), CONFIRMED);
        final long untouched = insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING);
        final List<Reservation> toDelete =
                List.of(em.find(Reservation.class, first), em.find(Reservation.class, second));

        // Act
        reservationDao.deleteAll(toDelete);

        // Assert
        assertEquals(0, countReservations(first));
        assertEquals(0, countReservations(second));
        assertEquals(1, countReservations(untouched));
    }

    @Test
    void deleteAllByTutorRemovesEveryReservationOfTheTutorAndNoOther() {
        // Arrange
        final long otherTutorId = insertUser("other.tutor@example.com", "Carla Gomez");
        insertTutorProfile(otherTutorId);
        final long pending = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long confirmed = insertReservation(tutorId, studentId, utc(12, 0), utc(13, 0), CONFIRMED);
        final long otherTutors = insertReservation(otherTutorId, studentId, utc(14, 0), utc(15, 0), PENDING);

        // Act
        final int deleted = reservationDao.deleteAllByTutor(tutor);

        // Assert
        assertEquals(2, deleted);
        assertEquals(0, countReservations(pending));
        assertEquals(0, countReservations(confirmed));
        assertEquals(1, countReservations(otherTutors));
    }

    @Test
    void findByTutorIsEmptyForAUserWhoIsNotATutor() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.findByTutor(student, 1, 10, null);

        // Assert
        assertTrue(page.getItems().isEmpty());
        assertEquals(0, page.getTotalItems());
    }

    @Test
    void recordClassInsertsAClassRecord() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        final Reservation reservation = em.find(Reservation.class, reservationId);

        // Act
        reservationDao.recordClass(reservation);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT tutor_id, student_id, review_prompted_at FROM class_records WHERE reservation_id = ?",
                reservationId);
        assertEquals(tutorId, ((Number) row.get("tutor_id")).longValue());
        assertEquals(studentId, ((Number) row.get("student_id")).longValue());
        assertNull(row.get("review_prompted_at"));
    }

    @Test
    void findStalePendingReturnsOnlyOldPendingReservationsWithTheirPeople() {
        // Arrange
        final OffsetDateTime cutoff = utc(12, 0);
        final long stale = insertReservationCreatedAt(
                tutorId, studentId, utc(10, 0), utc(11, 0), PENDING, cutoff.minusHours(1));
        insertReservationCreatedAt(tutorId, studentId, utc(13, 0), utc(14, 0), PENDING, cutoff.plusHours(1));
        insertReservationCreatedAt(tutorId, studentId, utc(15, 0), utc(16, 0), CONFIRMED, cutoff.minusHours(1));

        // Act
        final List<Reservation> found = reservationDao.findStalePending(cutoff);

        // Assert
        assertEquals(1, found.size());
        assertEquals(stale, found.get(0).getReservationId());
        assertEquals("Bruno Diaz", found.get(0).getTutor().getUser().getName());
        assertEquals("Ana Perez", found.get(0).getStudent().getName());
    }

    @Test
    void findCompletedAwaitingReviewPromptReturnsOnlyEndedUnpromptedClassesOldestFirst() {
        // Arrange
        final long later = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(later, tutorId, studentId, utc(11, 0));
        final long earlier = insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), CONFIRMED);
        insertClassRecord(earlier, tutorId, studentId, utc(9, 0));
        final long alreadyPrompted = insertReservation(tutorId, studentId, utc(6, 0), utc(7, 0), CONFIRMED);
        insertClassRecord(alreadyPrompted, tutorId, studentId, utc(7, 0));
        jdbcTemplate.getJdbcOperations().update(
                "UPDATE class_records SET review_prompted_at = ? WHERE reservation_id = ?",
                Timestamp.from(utc(7, 30).toInstant()), alreadyPrompted);
        final long notEnded = insertReservation(tutorId, studentId, utc(20, 0), utc(21, 0), CONFIRMED);
        insertClassRecord(notEnded, tutorId, studentId, utc(21, 0));

        // Act
        final List<ClassRecord> found = reservationDao.findCompletedAwaitingReviewPrompt(utc(12, 0), 10);

        // Assert
        assertEquals(List.of(earlier, later),
                found.stream().map(ClassRecord::getReservationId).collect(Collectors.toList()));
        assertEquals("Bruno Diaz", found.get(0).getTutor().getName());
        assertEquals("Ana Perez", found.get(0).getStudent().getName());
    }

    @Test
    void findCompletedAwaitingReviewPromptRespectsTheLimit() {
        // Arrange
        final long first = insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), CONFIRMED);
        insertClassRecord(first, tutorId, studentId, utc(9, 0));
        final long second = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(second, tutorId, studentId, utc(11, 0));

        // Act
        final List<ClassRecord> found = reservationDao.findCompletedAwaitingReviewPrompt(utc(12, 0), 1);

        // Assert
        assertEquals(1, found.size());
        assertEquals(first, found.get(0).getReservationId());
    }

    @Test
    void markReviewPromptedMarksOnlyTheGivenRecords() {
        // Arrange
        final long marked = insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), CONFIRMED);
        insertClassRecord(marked, tutorId, studentId, utc(9, 0));
        final long untouched = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(untouched, tutorId, studentId, utc(11, 0));
        final ClassRecord record = em.find(ClassRecord.class, marked);

        // Act
        reservationDao.markReviewPrompted(List.of(record), utc(12, 0));

        // Assert
        assertEquals(1, countPromptedClassRecords(marked));
        assertEquals(0, countPromptedClassRecords(untouched));
    }

    @Test
    void hasCompletedClassIsTrueWhenTheRecordedClassAlreadyEnded() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(reservationId, tutorId, studentId, utc(11, 0));

        // Act
        final boolean completed = reservationDao.hasCompletedClass(studentId, tutorId, utc(11, 0).plusSeconds(1));

        // Assert
        assertTrue(completed);
    }

    @Test
    void hasCompletedClassIsFalseWhenTheRecordedClassHasNotEndedYet() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(reservationId, tutorId, studentId, utc(11, 0));

        // Act
        final boolean completed = reservationDao.hasCompletedClass(studentId, tutorId, utc(11, 0).minusSeconds(1));

        // Assert
        assertFalse(completed);
    }

    @Test
    void hasCompletedClassIsFalseWithNoRecordAtAll() {
        // Arrange: tutor and student from @BeforeEach, no class record between them

        // Act
        final boolean completed = reservationDao.hasCompletedClass(studentId, tutorId, utc(11, 0));

        // Assert
        assertFalse(completed);
    }

    @Test
    void deleteClassRecordIfUpcomingRemovesAFutureRecord() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(reservationId, tutorId, studentId, utc(11, 0));
        final Reservation reservation = em.find(Reservation.class, reservationId);

        // Act
        reservationDao.deleteClassRecordIfUpcoming(reservation, utc(11, 0).minusSeconds(1));

        // Assert
        assertEquals(0, countClassRecords(reservationId));
    }

    @Test
    void deleteClassRecordIfUpcomingLeavesAPastRecordUntouched() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), CONFIRMED);
        insertClassRecord(reservationId, tutorId, studentId, utc(11, 0));
        final Reservation reservation = em.find(Reservation.class, reservationId);

        // Act
        reservationDao.deleteClassRecordIfUpcoming(reservation, utc(11, 0).plusSeconds(1));

        // Assert
        assertEquals(1, countClassRecords(reservationId));
    }

    @Test
    void deleteClassRecordsIfUpcomingRemovesOnlyTheUpcomingRecordsOfTheGivenReservations() {
        // Arrange
        final long upcoming = insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), CONFIRMED);
        insertClassRecord(upcoming, tutorId, studentId, utc(15, 0));
        final long past = insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), CONFIRMED);
        insertClassRecord(past, tutorId, studentId, utc(9, 0));
        final long notGiven = insertReservation(tutorId, studentId, utc(16, 0), utc(17, 0), CONFIRMED);
        insertClassRecord(notGiven, tutorId, studentId, utc(17, 0));
        final List<Reservation> given =
                List.of(em.find(Reservation.class, upcoming), em.find(Reservation.class, past));

        // Act
        reservationDao.deleteClassRecordsIfUpcoming(given, utc(12, 0));

        // Assert
        assertEquals(0, countClassRecords(upcoming));
        assertEquals(1, countClassRecords(past));
        assertEquals(1, countClassRecords(notGiven));
    }

    @Test
    void findByUserBetweenReturnsOnlyReservationsStartingInsideTheWindow() {
        // Arrange
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);
        final long inside = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(12, 0), utc(13, 0), PENDING);

        // Act
        final PageDTO<Reservation> found = reservationDao.findByUserBetween(
                student, utc(9, 0), utc(12, 0), null, null, 1, 10);

        // Assert
        assertEquals(1, found.getItems().size());
        assertEquals(1, found.getTotalItems());
        assertEquals(inside, found.getItems().get(0).getReservationId());
    }

    @Test
    void findByUserBetweenIncludesAReservationStartingExactlyAtFrom() {
        // Arrange
        final long atFrom = insertReservation(tutorId, studentId, utc(9, 0), utc(10, 0), PENDING);

        // Act
        final PageDTO<Reservation> found = reservationDao.findByUserBetween(
                student, utc(9, 0), utc(12, 0), null, null, 1, 10);

        // Assert
        assertEquals(1, found.getItems().size());
        assertEquals(atFrom, found.getItems().get(0).getReservationId());
    }

    @Test
    void findByUserBetweenReturnsBothRolesWhenRoleIsNull() {
        // Arrange
        insertTutorProfile(studentId);
        final long asTutor = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long asStudent = insertReservation(studentId, tutorId, utc(12, 0), utc(13, 0), PENDING);

        // Act
        final PageDTO<Reservation> found = reservationDao.findByUserBetween(
                tutorUser, utc(0, 0), utc(23, 0), null, null, 1, 10);

        // Assert
        assertEquals(List.of(asTutor, asStudent),
                found.getItems().stream().map(Reservation::getReservationId).collect(Collectors.toList()));
    }

    @Test
    void findByUserBetweenReturnsOnlyTutorReservationsWhenRoleIsTutor() {
        // Arrange
        final long asTutor = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertTutorProfile(studentId);
        insertReservation(studentId, tutorId, utc(12, 0), utc(13, 0), PENDING);

        // Act
        final PageDTO<Reservation> found = reservationDao.findByUserBetween(
                tutorUser, utc(0, 0), utc(23, 0), null, CalendarRole.TUTOR, 1, 10);

        // Assert
        assertEquals(1, found.getItems().size());
        assertEquals(asTutor, found.getItems().get(0).getReservationId());
    }

    @Test
    void findByUserBetweenReturnsOnlyStudentReservationsWhenRoleIsStudent() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertTutorProfile(studentId);
        final long asStudent = insertReservation(studentId, tutorId, utc(12, 0), utc(13, 0), PENDING);

        // Act
        final PageDTO<Reservation> found = reservationDao.findByUserBetween(
                tutorUser, utc(0, 0), utc(23, 0), null, CalendarRole.STUDENT, 1, 10);

        // Assert
        assertEquals(1, found.getItems().size());
        assertEquals(asStudent, found.getItems().get(0).getReservationId());
    }

    @Test
    void findByUserBetweenFiltersByState() {
        // Arrange
        final long pending = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(12, 0), utc(13, 0), CONFIRMED);

        // Act
        final PageDTO<Reservation> found = reservationDao.findByUserBetween(
                student, utc(0, 0), utc(23, 0), ReservationState.PENDING, null, 1, 10);

        // Assert
        assertEquals(1, found.getItems().size());
        assertEquals(1, found.getTotalItems());
        assertEquals(pending, found.getItems().get(0).getReservationId());
    }

    @Test
    void findByUserBetweenExcludesReservationsOfOtherUsers() {
        // Arrange
        final long otherStudentId = insertUser("other-student@example.com", "Other Student");
        insertReservation(tutorId, otherStudentId, utc(10, 0), utc(11, 0), PENDING);
        final long mine = insertReservation(tutorId, studentId, utc(12, 0), utc(13, 0), PENDING);

        // Act
        final PageDTO<Reservation> found = reservationDao.findByUserBetween(
                student, utc(0, 0), utc(23, 0), null, null, 1, 10);

        // Assert
        assertEquals(1, found.getItems().size());
        assertEquals(mine, found.getItems().get(0).getReservationId());
    }

    @Test
    void findByUserBetweenOrdersByStartThenId() {
        // Arrange
        final long first = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long second = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long earlier = insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);

        // Act
        final PageDTO<Reservation> found = reservationDao.findByUserBetween(
                student, utc(0, 0), utc(23, 0), null, null, 1, 10);

        // Assert
        assertEquals(List.of(earlier, first, second),
                found.getItems().stream().map(Reservation::getReservationId).collect(Collectors.toList()));
    }

    @Test
    void findByUserBetweenPageTwoSkipsTheEarliestReservation() {
        // Arrange
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING); // earliest, page 1
        final long middle = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING);

        // Act
        final PageDTO<Reservation> page2 = reservationDao.findByUserBetween(
                student, utc(0, 0), utc(23, 0), null, null, 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(3, page2.getTotalItems());
        assertEquals(middle, page2.getItems().get(0).getReservationId());
    }

    @Test
    void findByUserBetweenBreaksTimeStartTiesByIdAscending() {
        // Arrange
        final long lowerId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long higherId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page2 = reservationDao.findByUserBetween(
                student, utc(0, 0), utc(23, 0), null, null, 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(higherId, page2.getItems().get(0).getReservationId());
        assertTrue(higherId > lowerId);
    }

    @Test
    void findActiveByTutorBetweenWithoutPagingReturnsEveryMatchingReservationInOrder() {
        // Arrange
        final long first = insertReservation(tutorId, studentId, utc(9, 0), utc(10, 0), CONFIRMED);
        final long second = insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING);
        insertReservation(tutorId, studentId, utc(22, 0), utc(23, 0), CONFIRMED);

        // Act
        final List<Reservation> result = reservationDao.findActiveByTutorBetween(tutor, utc(8, 0), utc(20, 0));

        // Assert
        assertEquals(List.of(first, second),
                result.stream().map(Reservation::getReservationId).toList());
    }

    @Test
    void findByUserBetweenWithoutPagingReturnsEveryMatchingReservationInOrder() {
        // Arrange
        final long first = insertReservation(tutorId, studentId, utc(9, 0), utc(10, 0), CONFIRMED);
        final long second = insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING);
        insertReservation(tutorId, studentId, utc(23, 0), utc(23, 30), CONFIRMED);

        // Act
        final List<Reservation> result = reservationDao.findByUserBetween(
                student, utc(8, 0), utc(20, 0), null, CalendarRole.STUDENT);

        // Assert
        assertEquals(List.of(first, second),
                result.stream().map(Reservation::getReservationId).toList());
    }

    @Test
    void findConflictingWithSeriesMatchesOverlapOnOrAfterFirstClassDateInUtc() {
        // Arrange
        // 2026-11-03 is a Tuesday (weekday 1), series is 01:00-02:00 UTC.
        final long seriesId = insertRecurringReservation(
                tutorId, studentId, (short) 1, java.time.LocalTime.of(1, 0), java.time.LocalTime.of(2, 0),
                java.time.LocalDate.of(2026, 11, 3), PENDING);
        final ar.edu.itba.paw.model.RecurringReservation series =
                em.find(ar.edu.itba.paw.model.RecurringReservation.class, seriesId);

        // 2026-11-02 22:00-23:00 -03:00 == 2026-11-03 01:00-02:00 UTC -> CONFLICTS (UTC midnight crossing!)
        final long crossingConflict = insertReservation(
                tutorId, studentId,
                OffsetDateTime.parse("2026-11-02T22:00:00-03:00"),
                OffsetDateTime.parse("2026-11-02T23:00:00-03:00"),
                CONFIRMED);
        // Same weekday & time, one week BEFORE firstClassDate -> excluded
        insertReservation(
                tutorId, studentId,
                OffsetDateTime.parse("2026-10-27T01:00:00Z"),
                OffsetDateTime.parse("2026-10-27T02:00:00Z"),
                CONFIRMED);
        // Different weekday (Wednesday 2026-11-04 01:00-02:00 UTC) -> excluded
        insertReservation(
                tutorId, studentId,
                OffsetDateTime.parse("2026-11-04T01:00:00Z"),
                OffsetDateTime.parse("2026-11-04T02:00:00Z"),
                CONFIRMED);
        // Same weekday, non-overlapping time (2026-11-03 02:00-03:00 UTC) -> excluded
        insertReservation(
                tutorId, studentId,
                OffsetDateTime.parse("2026-11-03T02:00:00Z"),
                OffsetDateTime.parse("2026-11-03T03:00:00Z"),
                CONFIRMED);

        // Act
        final List<Reservation> conflicts = reservationDao.findConflictingWithSeries(series);

        // Assert
        assertEquals(List.of(crossingConflict),
                conflicts.stream().map(Reservation::getReservationId).toList());
    }

    @Test
    void findPendingRecurringConflictsGroupsOnlyPendingSeriesAndRespectsUntil() {
        // Arrange
        final long pendingTueId = insertRecurringReservation(
                tutorId, studentId, (short) 1, java.time.LocalTime.of(10, 0), java.time.LocalTime.of(11, 0),
                java.time.LocalDate.of(2026, 11, 3), PENDING);
        // Confirmed series must be ignored
        insertRecurringReservation(
                tutorId, studentId, (short) 2, java.time.LocalTime.of(10, 0), java.time.LocalTime.of(11, 0),
                java.time.LocalDate.of(2026, 11, 4), CONFIRMED);
        final long beforeUntil = insertReservation(
                tutorId, studentId,
                OffsetDateTime.parse("2026-11-03T10:00:00Z"),
                OffsetDateTime.parse("2026-11-03T11:00:00Z"),
                CONFIRMED);
        // After until bound -> excluded
        insertReservation(
                tutorId, studentId,
                OffsetDateTime.parse("2026-12-08T10:00:00Z"),
                OffsetDateTime.parse("2026-12-08T11:00:00Z"),
                CONFIRMED);
        // Matches only the CONFIRMED Wednesday series -> excluded
        insertReservation(
                tutorId, studentId,
                OffsetDateTime.parse("2026-11-04T10:00:00Z"),
                OffsetDateTime.parse("2026-11-04T11:00:00Z"),
                CONFIRMED);

        // Act
        final java.util.Map<Long, List<Reservation>> conflicts = reservationDao.findPendingRecurringConflicts(
                tutor.getUser(), OffsetDateTime.parse("2026-12-01T00:00:00Z"));

        // Assert
        assertEquals(1, conflicts.size());
        assertEquals(List.of(beforeUntil),
                conflicts.get(pendingTueId).stream().map(Reservation::getReservationId).toList());
    }

    private long insertRecurringReservation(final long forTutorId, final long forStudentId,
                                            final short weekday, final java.time.LocalTime start,
                                            final java.time.LocalTime end,
                                            final java.time.LocalDate firstClassDate, final String state) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO recurring_reservations "
                        + "(tutor_id, student_id, language_code, weekday, time_start, time_end, first_class_date, state, price, currency) "
                        + "VALUES (?, ?, 'en', ?, ?, ?, ?, ?, ?, ?)",
                forTutorId, forStudentId, weekday, java.sql.Time.valueOf(start), java.sql.Time.valueOf(end),
                java.sql.Date.valueOf(firstClassDate), state, PRICE, CURRENCY);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(recurring_reservation_id) FROM recurring_reservations", Long.class);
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

    private void insertStudentLanguage(final long forStudentId, final String languageCode, final String level) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO student_languages (student_id, language_code, level) VALUES (?, ?, ?)",
                forStudentId, languageCode, level);
    }

    private void insertTutorLanguage(final long forTutorId, final String languageCode, final String minLevel,
                                     final String maxLevel) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO tutor_languages (tutor_id, language_code, min_level, max_level, hourly_rate, currency) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                forTutorId, languageCode, minLevel, maxLevel, PRICE, CURRENCY);
    }

    private long insertReservation(final long forTutorId, final long forStudentId, final OffsetDateTime start,
                                   final OffsetDateTime end, final String state) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reservations (tutor_id, student_id, language_code, time_start, time_end, state, price, currency) "
                        + "VALUES (?, ?, 'en', ?, ?, ?, ?, ?)",
                forTutorId, forStudentId, Timestamp.from(start.toInstant()), Timestamp.from(end.toInstant()),
                state, PRICE, CURRENCY);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(reservation_id) FROM reservations", Long.class);
    }

    private long insertReservationCreatedAt(final long forTutorId, final long forStudentId,
                                            final OffsetDateTime start, final OffsetDateTime end,
                                            final String state, final OffsetDateTime createdAt) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO reservations "
                        + "(tutor_id, student_id, language_code, time_start, time_end, state, price, currency, created_at) "
                        + "VALUES (?, ?, 'en', ?, ?, ?, ?, ?, ?)",
                forTutorId, forStudentId, Timestamp.from(start.toInstant()), Timestamp.from(end.toInstant()),
                state, PRICE, CURRENCY, Timestamp.from(createdAt.toInstant()));
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(reservation_id) FROM reservations", Long.class);
    }

    private int countReservations(final long reservationId) {
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM reservations WHERE reservation_id = ?", Integer.class, reservationId);
    }

    private int countPromptedClassRecords(final long reservationId) {
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM class_records WHERE reservation_id = ? AND review_prompted_at IS NOT NULL",
                Integer.class, reservationId);
    }

    private int countClassRecords(final long reservationId) {
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM class_records WHERE reservation_id = ?", Integer.class, reservationId);
    }

    private void insertClassRecord(final long reservationId, final long forTutorId, final long forStudentId,
                                   final OffsetDateTime timeEnd) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO class_records (reservation_id, tutor_id, student_id, time_end) VALUES (?, ?, ?, ?)",
                reservationId, forTutorId, forStudentId, Timestamp.from(timeEnd.toInstant()));
    }

    private static OffsetDateTime utc(final int hour, final int minute) {
        return OffsetDateTime.of(2026, 9, 7, hour, minute, 0, 0, ZoneOffset.UTC);
    }

    @Test
    void confirmSyncsTheManagedReservationWithTheConfirmedRow() {
        // Arrange
        final long reservationId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final Reservation managed = em.find(Reservation.class, reservationId);

        // Act
        final int updated = reservationDao.confirm(managed);

        // Assert
        assertEquals(1, updated);
        assertEquals(ReservationState.CONFIRMED, managed.getState());
        em.flush();
        final String state = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT state FROM reservations WHERE reservation_id = ?", String.class, reservationId);
        assertEquals(CONFIRMED, state);
    }

    @Test
    void searchByStudentReturnsOnlyThatStudentsReservations() {
        // Arrange
        final long otherStudentId = insertUser("other-student@example.com", "Other Student");
        final long own = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, otherStudentId, utc(14, 0), utc(15, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, null, null, null), 1, 10);

        // Assert
        assertEquals(List.of(own), idsOf(page));
    }

    @Test
    void searchByTutorReturnsOnlyThatTutorsReservations() {
        // Arrange
        final long otherTutorId = insertUser("other-tutor@example.com", "Other Tutor");
        insertTutorProfile(otherTutorId);
        final long own = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(otherTutorId, studentId, utc(14, 0), utc(15, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(null, tutorId, null, null, null), 1, 10);

        // Assert
        assertEquals(List.of(own), idsOf(page));
    }

    @Test
    void searchFiltersByState() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long confirmed = insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), CONFIRMED);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, ReservationState.CONFIRMED, null, null), 1, 10);

        // Assert
        assertEquals(List.of(confirmed), idsOf(page));
    }

    @Test
    void searchWithoutFiltersReturnsEveryReservation() {
        // Arrange
        final long otherStudentId = insertUser("other-student@example.com", "Other Student");
        final long first = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long second = insertReservation(tutorId, otherStudentId, utc(14, 0), utc(15, 0), CONFIRMED);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(null, null, null, null, null), 1, 10);

        // Assert
        assertEquals(List.of(second, first), idsOf(page));
    }

    @Test
    void searchCountsTheTotalWithTheSameFiltersAsThePage() {
        // Arrange
        final long otherStudentId = insertUser("other-student@example.com", "Other Student");
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(12, 0), utc(13, 0), CONFIRMED);
        insertReservation(tutorId, otherStudentId, utc(14, 0), utc(15, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, ReservationState.PENDING, null, null), 1, 1);

        // Assert
        assertEquals(2, page.getTotalItems());
        assertEquals(1, page.getItems().size());
    }

    @Test
    void searchPageTwoSkipsTheNewestReservation() {
        // Arrange
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);
        final long middle = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING); // newest, page 1

        // Act
        final PageDTO<Reservation> page2 = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, null, null, null), 2, 1);

        // Assert
        assertEquals(List.of(middle), idsOf(page2));
    }

    @Test
    void searchBreaksTimeStartTiesByIdDescending() {
        // Arrange
        final long lowerId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        final long higherId = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, null, null, null), 1, 10);

        // Assert
        assertEquals(List.of(higherId, lowerId), idsOf(page));
    }

    @Test
    void searchLoadsTheTutorWithItsUserAndTheStudent() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);
        em.clear();

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, null, null, null), 1, 10);

        // Assert
        final Reservation reservation = page.getItems().get(0);
        final PersistenceUnitUtil util = em.getEntityManagerFactory().getPersistenceUnitUtil();
        assertTrue(util.isLoaded(reservation, "tutor"));
        assertTrue(util.isLoaded(reservation.getTutor(), "user"));
        assertTrue(util.isLoaded(reservation, "student"));
    }

    @Test
    void searchPageWhoseOffsetOverflowsAnIntIsEmpty() {
        // Arrange
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, null, null, null), Integer.MAX_VALUE, 10);

        // Assert
        assertTrue(page.getItems().isEmpty());
        assertEquals(1, page.getTotalItems());
    }

    @Test
    void searchFromIncludesAClassStartingExactlyAtFrom() {
        // Arrange
        insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);
        final long atFrom = insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, null, utc(10, 0), null), 1, 10);

        // Assert
        assertEquals(List.of(atFrom), idsOf(page));
    }

    @Test
    void searchToLeavesOutAClassStartingExactlyAtTo() {
        // Arrange
        final long before = insertReservation(tutorId, studentId, utc(8, 0), utc(9, 0), PENDING);
        insertReservation(tutorId, studentId, utc(10, 0), utc(11, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, null, null, utc(10, 0)), 1, 10);

        // Assert
        assertEquals(List.of(before), idsOf(page));
    }

    @Test
    void searchRangeCountsOnlyTheClassesStartingInside() {
        // Arrange
        insertReservation(tutorId, studentId, utc(7, 0), utc(8, 0), PENDING);
        insertReservation(tutorId, studentId, utc(9, 0), utc(10, 0), PENDING);
        insertReservation(tutorId, studentId, utc(11, 0), utc(12, 0), CONFIRMED);
        insertReservation(tutorId, studentId, utc(14, 0), utc(15, 0), PENDING);

        // Act
        final PageDTO<Reservation> page = reservationDao.search(
                new ReservationSearchCriteriaDTO(studentId, null, null, utc(9, 0), utc(14, 0)), 1, 1);

        // Assert
        assertEquals(2, page.getTotalItems());
    }

    private static List<Long> idsOf(final PageDTO<Reservation> page) {
        return page.getItems().stream().map(Reservation::getReservationId).collect(Collectors.toList());
    }
}
