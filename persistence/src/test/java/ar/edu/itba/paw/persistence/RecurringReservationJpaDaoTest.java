package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.ProficiencyLevel;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.RecurringReservationSearchCriteriaDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestPersistenceConfig.class)
@Transactional
class RecurringReservationJpaDaoTest {

    private static final String CURRENCY = "ARS";
    private static final BigDecimal PRICE = new BigDecimal("8000.00");
    private static final String PENDING = "PENDING";
    private static final String CONFIRMED = "CONFIRMED";
    private static final short MONDAY = 0;
    private static final short TUESDAY = 1;

    @Autowired
    private RecurringReservationJpaDao recurringReservationDao;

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
    void createInsertsAPendingRecurringReservation() {
        // Arrange
        final LocalTime start = LocalTime.of(10, 0);
        final LocalTime end = LocalTime.of(11, 0);
        final LocalDate firstClassDate = LocalDate.now();

        // Act
        final RecurringReservation created = recurringReservationDao.create(
                tutor, student, Language.EN, MONDAY, start, end, firstClassDate, PRICE, CURRENCY);

        // Assert
        em.flush();
        final Map<String, Object> row = jdbcTemplate.getJdbcOperations().queryForMap(
                "SELECT tutor_id, student_id, language_code, weekday, time_start, time_end, first_class_date, state, price, currency "
                        + "FROM recurring_reservations WHERE recurring_reservation_id = ?",
                created.getRecurringReservationId());
        assertEquals(tutorId, ((Number) row.get("tutor_id")).longValue());
        assertEquals(studentId, ((Number) row.get("student_id")).longValue());
        assertEquals("en", row.get("language_code"));
        assertEquals(MONDAY, ((Number) row.get("weekday")).shortValue());
        assertEquals(Time.valueOf(start), row.get("time_start"));
        assertEquals(Time.valueOf(end), row.get("time_end"));
        assertEquals(java.sql.Date.valueOf(firstClassDate), row.get("first_class_date"));
        assertEquals(PENDING, row.get("state"));
        assertEquals(0, PRICE.compareTo((BigDecimal) row.get("price")));
        assertEquals(CURRENCY, row.get("currency"));
    }

    @Test
    void findByIdMapsEveryColumn() {
        // Arrange
        final LocalDate firstClassDate = LocalDate.of(2026, 11, 2);
        final long id = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(14, 0), LocalTime.of(15, 30), firstClassDate, CONFIRMED);

        // Act
        final Optional<RecurringReservation> found = recurringReservationDao.findById(id);

        // Assert
        assertTrue(found.isPresent());
        final RecurringReservation r = found.get();
        assertEquals(id, r.getRecurringReservationId());
        assertEquals(tutorId, r.getTutor().getId());
        assertEquals(studentId, r.getStudent().getUserId());
        assertEquals(Language.EN, r.getLanguage());
        assertEquals(MONDAY, r.getWeekday());
        assertEquals(LocalTime.of(14, 0), r.getTimeStart());
        assertEquals(LocalTime.of(15, 30), r.getTimeEnd());
        assertEquals(firstClassDate, r.getFirstClassDate());
        assertEquals(ReservationState.CONFIRMED, r.getState());
        assertEquals(0, PRICE.compareTo(r.getPrice()));
        assertEquals(CURRENCY, r.getCurrency());
    }

    @Test
    void findActiveByTutorIncludesPendingAndConfirmed() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(14, 0), LocalTime.of(15, 0), CONFIRMED);

        // Act
        final PageDTO<RecurringReservation> active = recurringReservationDao.findActiveByTutor(tutor, 1, 10);

        // Assert
        assertEquals(2, active.getItems().size());
        assertEquals(2, active.getTotalItems());
        assertEquals(ReservationState.PENDING, active.getItems().get(0).getState());
        assertEquals(ReservationState.CONFIRMED, active.getItems().get(1).getState());
    }

    @Test
    void findActiveByTutorPageTwoSkipsTheFirstItem() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 0), PENDING);
        final long middle = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(14, 0), LocalTime.of(15, 0), PENDING);

        // Act
        final PageDTO<RecurringReservation> page2 = recurringReservationDao.findActiveByTutor(tutor, 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(3, page2.getTotalItems());
        assertEquals(middle, page2.getItems().get(0).getRecurringReservationId());
    }

    @Test
    void findActiveByTutorBreaksWeekdayAndTimeStartTiesByIdAscending() {
        // Arrange
        final long lowerId = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        final long higherId = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);

        // Act
        final PageDTO<RecurringReservation> page2 = recurringReservationDao.findActiveByTutor(tutor, 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(higherId, page2.getItems().get(0).getRecurringReservationId());
        assertTrue(higherId > lowerId);
    }

    @Test
    void hasOverlappingReservationIsTrueWhenStartingInside() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(12, 0), CONFIRMED);

        // Act
        final boolean overlaps = recurringReservationDao.hasOverlappingReservation(
                tutor, MONDAY, LocalTime.of(11, 0), LocalTime.of(13, 0));

        // Assert
        assertTrue(overlaps);
    }

    @Test
    void hasOverlappingReservationIsTrueWhenEndingInside() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(12, 0), CONFIRMED);

        // Act
        final boolean overlaps = recurringReservationDao.hasOverlappingReservation(
                tutor, MONDAY, LocalTime.of(9, 0), LocalTime.of(11, 0));

        // Assert
        assertTrue(overlaps);
    }

    @Test
    void hasOverlappingReservationIsTrueWhenCompletelyWithin() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(12, 0), CONFIRMED);

        // Act
        final boolean overlaps = recurringReservationDao.hasOverlappingReservation(
                tutor, MONDAY, LocalTime.of(10, 30), LocalTime.of(11, 30));

        // Assert
        assertTrue(overlaps);
    }

    @Test
    void hasOverlappingReservationIsFalseWhenTouchingBoundaries() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(12, 0), CONFIRMED);

        // Act
        final boolean overlaps = recurringReservationDao.hasOverlappingReservation(
                tutor, MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0));

        // Assert
        assertFalse(overlaps);
    }

    @Test
    void hasOverlappingReservationIsFalseForDifferentWeekday() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(12, 0), CONFIRMED);

        // Act
        final boolean overlaps = recurringReservationDao.hasOverlappingReservation(
                tutor, TUESDAY, LocalTime.of(10, 0), LocalTime.of(12, 0));

        // Assert
        assertFalse(overlaps);
    }

    @Test
    void countPendingByTutorAndStudentCountsOnlyPending() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);

        // Act
        final int count = recurringReservationDao.countPendingByTutorAndStudent(tutor, student);

        // Assert
        assertEquals(1, count);
    }

    @Test
    void findByStudentJoinsTutorInfo() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.findByStudent(student, 1, 10);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals("Bruno Diaz", page.getItems().get(0).getTutor().getUser().getName());
        assertEquals("tutor@example.com", page.getItems().get(0).getTutor().getUser().getEmail());
    }

    @Test
    void findByTutorJoinsStudentInfo() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.findByTutor(tutorUser, 1, 10);

        // Assert
        assertEquals(1, page.getItems().size());
        assertEquals("Ana Perez", page.getItems().get(0).getStudent().getName());
        assertEquals("student@example.com", page.getItems().get(0).getStudent().getEmail());
    }

    @Test
    void findByTutorReturnsOneItemPerReservationWhenTheStudentStudiesSeveralLanguages() {
        // Arrange
        insertStudentLanguage(studentId, "en", "B1");
        insertStudentLanguage(studentId, "fr", "A2");
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0), CONFIRMED);

        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.findByTutor(tutorUser, 1, 10);

        // Assert
        assertEquals(2, page.getItems().size());
        assertEquals(2, page.getTotalItems());
    }

    @Test
    void findByStudentReturnsOneItemPerReservationWhenTheTutorOffersSeveralLanguages() {
        // Arrange
        insertTutorLanguage(tutorId, "en", "A1", "B2");
        insertTutorLanguage(tutorId, "fr", "A1", "B1");
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0), CONFIRMED);

        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.findByStudent(student, 1, 10);

        // Assert
        assertEquals(2, page.getItems().size());
        assertEquals(2, page.getTotalItems());
    }

    @Test
    void findByTutorLoadsTheLevelTheStudentHasInTheClassLanguage() {
        // Arrange
        insertStudentLanguage(studentId, "en", "B1");
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.findByTutor(tutorUser, 1, 10);

        // Assert
        em.clear(); // detach, so lazy loading cannot mask a missing fetch
        assertEquals(Optional.of(ProficiencyLevel.B1),
                page.getItems().get(0).getStudent().findLevel(Language.EN));
    }

    @Test
    void findByTutorLoadsNoLevelWhenTheStudentDoesNotStudyTheClassLanguage() {
        // Arrange
        insertStudentLanguage(studentId, "fr", "A2");
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.findByTutor(tutorUser, 1, 10);

        // Assert
        em.clear(); // detach, so lazy loading cannot mask a missing fetch
        assertTrue(page.getItems().get(0).getStudent().findLevel(Language.EN).isEmpty());
    }

    @Test
    void findByStudentLoadsTheTutorWithItsUserAndTheLevelsItTeaches() {
        // Arrange
        insertTutorLanguage(tutorId, "en", "A1", "B2");
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.findByStudent(student, 1, 10);

        // Assert
        em.clear(); // detach, so lazy loading cannot mask a missing fetch
        final Tutor loaded = page.getItems().get(0).getTutor();
        assertEquals("Bruno Diaz", loaded.getUser().getName());
        final TutorLanguage offered = loaded.findLanguage(Language.EN).orElseThrow(AssertionError::new);
        assertEquals(ProficiencyLevel.A1, offered.getMinLevel());
        assertEquals(ProficiencyLevel.B2, offered.getMaxLevel());
    }

    @Test
    void confirmUpdatesPendingToConfirmed() {
        // Arrange
        final long id = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        final RecurringReservation reservation = em.find(RecurringReservation.class, id);

        // Act
        final int updated = recurringReservationDao.confirm(reservation);

        // Assert
        assertEquals(1, updated);
        final String state = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT state FROM recurring_reservations WHERE recurring_reservation_id = ?",
                String.class, id);
        assertEquals(CONFIRMED, state);
    }

    @Test
    void confirmWhenAlreadyConfirmedReturnsZero() {
        // Arrange
        final long id = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        final RecurringReservation reservation = em.find(RecurringReservation.class, id);

        // Act
        final int updated = recurringReservationDao.confirm(reservation);

        // Assert
        assertEquals(0, updated);
    }

    @Test
    void updateClassInfoStoresTheTextOnTheRecurringReservation() {
        // Arrange
        final long id = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        final RecurringReservation reservation = em.find(RecurringReservation.class, id);
        final String info = "Av. Santa Fe 1234, Piso 3, Palermo";

        // Act
        recurringReservationDao.updateClassInfo(reservation, info);

        // Assert
        em.flush();
        final String stored = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT class_info FROM recurring_reservations WHERE recurring_reservation_id = ?",
                String.class, id);
        assertEquals(info, stored);
    }

    @Test
    void deleteRemovesRow() {
        // Arrange
        final long id = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        final RecurringReservation reservation = em.find(RecurringReservation.class, id);

        // Act
        recurringReservationDao.delete(reservation);

        // Assert
        final Integer count = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM recurring_reservations WHERE recurring_reservation_id = ?",
                Integer.class, id);
        assertEquals(0, count);
    }

    @Test
    void deleteAllByTutorRemovesEveryWeeklyClassOfTheTutorAndNoOther() {
        // Arrange
        final long otherTutorId = insertUser("other.tutor@example.com", "Carla Gomez");
        insertTutorProfile(otherTutorId);
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0), CONFIRMED);
        final long otherTutors = insertRecurringReservation(otherTutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);

        // Act
        final int deleted = recurringReservationDao.deleteAllByTutor(tutor);

        // Assert
        assertEquals(2, deleted);
        assertEquals(0, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM recurring_reservations WHERE tutor_id = ?", Integer.class, tutorId));
        assertEquals(1, jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT COUNT(*) FROM recurring_reservations WHERE recurring_reservation_id = ?",
                Integer.class, otherTutors));
    }

    @Test
    void findActiveByUserReturnsBothRolesWhenRoleIsNull() {
        // Arrange
        insertTutorProfile(studentId);
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        final long asStudent = insertRecurringReservation(tutorId, studentId, TUESDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, CONFIRMED);
        final long asTutor = insertRecurringReservation(studentId, tutorId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, PENDING);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> result = recurringReservationDao.findActiveByUser(
                em.find(User.class, studentId), null, null, bound, 1, 10);

        // Assert
        assertEquals(List.of(asTutor, asStudent), ids(result));
    }

    @Test
    void findActiveByUserReturnsOnlyTutorSeriesWhenRoleIsTutor() {
        // Arrange
        insertTutorProfile(studentId);
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        insertRecurringReservation(tutorId, studentId, TUESDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, CONFIRMED);
        final long asTutor = insertRecurringReservation(studentId, tutorId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, PENDING);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> result = recurringReservationDao.findActiveByUser(
                em.find(User.class, studentId), CalendarRole.TUTOR, null, bound, 1, 10);

        // Assert
        assertEquals(List.of(asTutor), ids(result));
    }

    @Test
    void findActiveByUserReturnsOnlyStudentSeriesWhenRoleIsStudent() {
        // Arrange
        insertTutorProfile(studentId);
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        final long asStudent = insertRecurringReservation(tutorId, studentId, TUESDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, CONFIRMED);
        insertRecurringReservation(studentId, tutorId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, PENDING);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> result = recurringReservationDao.findActiveByUser(
                em.find(User.class, studentId), CalendarRole.STUDENT, null, bound, 1, 10);

        // Assert
        assertEquals(List.of(asStudent), ids(result));
    }

    @Test
    void findActiveByUserFiltersByState() {
        // Arrange
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        final long confirmed = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, CONFIRMED);
        insertRecurringReservation(tutorId, studentId, TUESDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, PENDING);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> result = recurringReservationDao.findActiveByUser(
                em.find(User.class, studentId), null, ReservationState.CONFIRMED, bound, 1, 10);

        // Assert
        assertEquals(List.of(confirmed), ids(result));
    }

    @Test
    void findActiveByUserExcludesSeriesStartingAfterTheBound() {
        // Arrange
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        final long onBound = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, CONFIRMED);
        insertRecurringReservation(tutorId, studentId, TUESDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound.plusDays(1), CONFIRMED);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> result = recurringReservationDao.findActiveByUser(
                em.find(User.class, studentId), null, null, bound, 1, 10);

        // Assert
        assertEquals(List.of(onBound), ids(result));
    }

    @Test
    void findActiveByUserWithoutABoundReturnsSeriesStartingAnyTime() {
        // Arrange
        final long soon = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), LocalDate.of(2026, 11, 30), CONFIRMED);
        final long later = insertRecurringReservation(tutorId, studentId, TUESDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), LocalDate.of(2030, 1, 1), CONFIRMED);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> result = recurringReservationDao.findActiveByUser(
                em.find(User.class, studentId), null, null, null, 1, 10);

        // Assert
        assertEquals(List.of(soon, later), ids(result));
    }

    @Test
    void findByTutorIsEmptyForAUserWhoIsNotATutor() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.findByTutor(student, 1, 10);

        // Assert
        assertTrue(page.getItems().isEmpty());
        assertEquals(0, page.getTotalItems());
    }

    @Test
    void findActiveByUserExcludesOtherUsers() {
        // Arrange
        final long otherId = insertUser("other@example.com", "Carla Gomez");
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        final long mine = insertRecurringReservation(tutorId, studentId, MONDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, CONFIRMED);
        insertRecurringReservation(tutorId, otherId, TUESDAY,
                LocalTime.of(10, 0), LocalTime.of(11, 0), bound, CONFIRMED);
        em.flush();
        em.clear();

        // Act
        final PageDTO<RecurringReservation> result = recurringReservationDao.findActiveByUser(
                em.find(User.class, studentId), null, null, bound, 1, 10);

        // Assert
        assertEquals(List.of(mine), ids(result));
    }

    @Test
    void findActiveByUserPageTwoSkipsTheFirstItem() {
        // Arrange
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 0), bound, PENDING);
        final long middle = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), bound, CONFIRMED);
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(14, 0), LocalTime.of(15, 0), bound, PENDING);

        // Act
        final PageDTO<RecurringReservation> page2 = recurringReservationDao.findActiveByUser(
                student, null, null, bound, 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(3, page2.getTotalItems());
        assertEquals(middle, page2.getItems().get(0).getRecurringReservationId());
    }

    @Test
    void findActiveByUserBreaksWeekdayAndTimeStartTiesByIdAscending() {
        // Arrange
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        final long lowerId = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), bound, PENDING);
        final long higherId = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), bound, PENDING);

        // Act
        final PageDTO<RecurringReservation> page2 = recurringReservationDao.findActiveByUser(
                student, null, null, bound, 2, 1);

        // Assert
        assertEquals(1, page2.getItems().size());
        assertEquals(higherId, page2.getItems().get(0).getRecurringReservationId());
        assertTrue(higherId > lowerId);
    }

    @Test
    void findActiveByTutorWithoutPagingReturnsEverySeriesInOrder() {
        // Arrange
        final long tuesday = insertRecurringReservation(
                tutorId, studentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);
        final long monday = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0), PENDING);

        // Act
        final List<RecurringReservation> result = recurringReservationDao.findActiveByTutor(tutor);

        // Assert
        assertEquals(List.of(monday, tuesday),
                result.stream().map(RecurringReservation::getRecurringReservationId).toList());
    }

    @Test
    void findActiveByUserWithoutPagingFiltersByRoleStateAndDate() {
        // Arrange
        final LocalDate bound = LocalDate.of(2026, 11, 30);
        final long matching = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0),
                LocalDate.of(2026, 11, 10), CONFIRMED);
        insertRecurringReservation(
                tutorId, studentId, TUESDAY, LocalTime.of(9, 0), LocalTime.of(10, 0),
                LocalDate.of(2026, 11, 10), PENDING);
        insertRecurringReservation(
                tutorId, studentId, TUESDAY, LocalTime.of(11, 0), LocalTime.of(12, 0),
                LocalDate.of(2026, 12, 15), CONFIRMED);

        // Act
        final List<RecurringReservation> result = recurringReservationDao.findActiveByUser(
                student, CalendarRole.STUDENT, ReservationState.CONFIRMED, bound);

        // Assert
        assertEquals(List.of(matching),
                result.stream().map(RecurringReservation::getRecurringReservationId).toList());
    }

    @Test
    void searchByStudentReturnsOnlyThatStudentsSeries() {
        // Arrange
        final long otherStudentId = insertUser("other-student@example.com", "Other Student");
        final long own = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        insertRecurringReservation(tutorId, otherStudentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(studentId, null, null), 1, 10);

        // Assert
        assertEquals(List.of(own), ids(page));
    }

    @Test
    void searchByTutorReturnsOnlyThatTutorsSeries() {
        // Arrange
        final long otherTutorId = insertUser("other-tutor@example.com", "Other Tutor");
        insertTutorProfile(otherTutorId);
        final long own = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        insertRecurringReservation(otherTutorId, studentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(null, tutorId, null), 1, 10);

        // Assert
        assertEquals(List.of(own), ids(page));
    }

    @Test
    void searchFiltersByState() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        final long confirmed = insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), CONFIRMED);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(studentId, null, ReservationState.CONFIRMED), 1, 10);

        // Assert
        assertEquals(List.of(confirmed), ids(page));
    }

    @Test
    void searchWithoutFiltersReturnsEverySeries() {
        // Arrange
        final long otherStudentId = insertUser("other-student@example.com", "Other Student");
        final long older = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0),
                LocalTime.of(11, 0), LocalDate.of(2026, 10, 26), PENDING);
        final long newer = insertRecurringReservation(tutorId, otherStudentId, TUESDAY, LocalTime.of(10, 0),
                LocalTime.of(11, 0), LocalDate.of(2026, 11, 3), CONFIRMED);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(null, null, null), 1, 10);

        // Assert
        assertEquals(List.of(newer, older), ids(page));
    }

    @Test
    void searchCountsTheTotalWithTheSameFiltersAsThePage() {
        // Arrange
        final long otherStudentId = insertUser("other-student@example.com", "Other Student");
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 0), PENDING);
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0), CONFIRMED);
        insertRecurringReservation(tutorId, otherStudentId, MONDAY, LocalTime.of(14, 0), LocalTime.of(15, 0), PENDING);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(studentId, null, ReservationState.PENDING), 1, 1);

        // Assert
        assertEquals(2, page.getTotalItems());
        assertEquals(1, page.getItems().size());
    }

    @Test
    void searchOrdersByTheFirstClassNewestFirstThenByTime() {
        // Arrange
        final LocalDate day = LocalDate.of(2026, 11, 2);
        final long earlyLastWeek = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(20, 0),
                LocalTime.of(21, 0), day.minusWeeks(1), PENDING);
        final long morning = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(8, 0),
                LocalTime.of(9, 0), day, PENDING);
        final long evening = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(18, 0),
                LocalTime.of(19, 0), day, PENDING);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(studentId, null, null), 1, 10);

        // Assert
        assertEquals(List.of(evening, morning, earlyLastWeek), ids(page));
    }

    @Test
    void searchBreaksTiesByIdDescending() {
        // Arrange
        final long lowerId = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        final long higherId = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(studentId, null, null), 1, 10);

        // Assert
        assertEquals(List.of(higherId, lowerId), ids(page));
    }

    @Test
    void searchPageTwoSkipsTheNewestSeries() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 0), PENDING);
        final long middle = insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(14, 0), LocalTime.of(15, 0), PENDING);

        // Act
        final PageDTO<RecurringReservation> page2 = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(studentId, null, null), 2, 1);

        // Assert
        assertEquals(List.of(middle), ids(page2));
    }

    @Test
    void searchPageWhoseOffsetOverflowsAnIntIsEmpty() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(studentId, null, null), Integer.MAX_VALUE, 50);

        // Assert
        assertTrue(page.getItems().isEmpty());
        assertEquals(1, page.getTotalItems());
    }

    @Test
    void searchLoadsTheTutorWithItsUserAndTheStudent() {
        // Arrange
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        em.clear();

        // Act
        final PageDTO<RecurringReservation> page = recurringReservationDao.search(
                new RecurringReservationSearchCriteriaDTO(studentId, null, null), 1, 10);

        // Assert
        final RecurringReservation series = page.getItems().get(0);
        final PersistenceUnitUtil util = em.getEntityManagerFactory().getPersistenceUnitUtil();
        assertTrue(util.isLoaded(series, "tutor"));
        assertTrue(util.isLoaded(series.getTutor(), "user"));
        assertTrue(util.isLoaded(series, "student"));
    }

    private static List<Long> ids(final PageDTO<RecurringReservation> page) {
        return page.getItems().stream().map(RecurringReservation::getRecurringReservationId).toList();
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

    private long insertRecurringReservation(final long forTutorId, final long forStudentId,
                                            final short weekday, final LocalTime start, final LocalTime end,
                                            final String state) {
        return insertRecurringReservation(forTutorId, forStudentId, weekday, start, end, LocalDate.now(), state);
    }

    private long insertRecurringReservation(final long forTutorId, final long forStudentId,
                                            final short weekday, final LocalTime start, final LocalTime end,
                                            final LocalDate firstClassDate, final String state) {
        jdbcTemplate.getJdbcOperations().update(
                "INSERT INTO recurring_reservations "
                        + "(tutor_id, student_id, language_code, weekday, time_start, time_end, first_class_date, state, price, currency) "
                        + "VALUES (?, ?, 'en', ?, ?, ?, ?, ?, ?, ?)",
                forTutorId, forStudentId, weekday, Time.valueOf(start), Time.valueOf(end),
                java.sql.Date.valueOf(firstClassDate), state, PRICE, CURRENCY);
        return jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT MAX(recurring_reservation_id) FROM recurring_reservations", Long.class);
    }

    @Test
    void hasOverlappingReservationOnDateReturnsTrueWhenOnFirstClassDate() {
        // Arrange
        final LocalDate firstClass = LocalDate.of(2026, 10, 27);
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), firstClass, CONFIRMED);

        // Act
        final boolean overlaps = recurringReservationDao.hasOverlappingReservationOnDate(
                tutor, firstClass, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));

        // Assert
        assertTrue(overlaps);
    }

    @Test
    void hasOverlappingReservationOnDateReturnsTrueWhenAfterFirstClassDate() {
        // Arrange
        final LocalDate firstClass = LocalDate.of(2026, 10, 27);
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), firstClass, CONFIRMED);

        // Act
        final boolean overlaps = recurringReservationDao.hasOverlappingReservationOnDate(
                tutor, firstClass.plusWeeks(1), TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));

        // Assert
        assertTrue(overlaps);
    }

    @Test
    void hasOverlappingReservationOnDateReturnsFalseWhenBeforeFirstClassDate() {
        // Arrange
        final LocalDate firstClass = LocalDate.of(2026, 10, 27);
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), firstClass, CONFIRMED);

        // Act
        final boolean overlaps = recurringReservationDao.hasOverlappingReservationOnDate(
                tutor, LocalDate.of(2026, 10, 20), TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));

        // Assert
        assertFalse(overlaps);
    }

    @Test
    void findConfirmedInWeekdayReturnsOnlyConfirmedOnWeekdayOnOrBeforeDate() {
        // Arrange
        final LocalDate targetDate = LocalDate.of(2026, 10, 27); // A Tuesday
        // 1. Confirmed on Tuesday, first class on or before targetDate -> Should match
        final long idMatch = insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), targetDate, CONFIRMED);
        // 2. Confirmed on Tuesday, but first class is in the future (after targetDate) -> Should NOT match
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(14, 0), LocalTime.of(15, 0), targetDate.plusWeeks(1), CONFIRMED);
        // 3. Pending on Tuesday -> Should NOT match
        insertRecurringReservation(tutorId, studentId, TUESDAY, LocalTime.of(16, 0), LocalTime.of(17, 0), targetDate, PENDING);
        // 4. Confirmed on Monday -> Should NOT match
        insertRecurringReservation(tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), targetDate, CONFIRMED);

        // Act
        final PageDTO<RecurringReservation> result = recurringReservationDao.findConfirmedInWeekday(TUESDAY, targetDate, 1, 10);

        // Assert
        assertEquals(1, result.getTotalItems());
        assertEquals(1, result.getItems().size());
        assertEquals(idMatch, result.getItems().get(0).getRecurringReservationId());
        // Verify joined entities are fetched
        assertEquals(tutorId, result.getItems().get(0).getTutor().getId());
        assertEquals(studentId, result.getItems().get(0).getStudent().getUserId());
    }

    @Test
    void confirmSyncsTheManagedRecurringReservationWithTheConfirmedRow() {
        // Arrange
        final long id = insertRecurringReservation(
                tutorId, studentId, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), PENDING);
        final RecurringReservation managed = em.find(RecurringReservation.class, id);

        // Act
        final int updated = recurringReservationDao.confirm(managed);

        // Assert
        assertEquals(1, updated);
        assertEquals(ReservationState.CONFIRMED, managed.getState());
        em.flush();
        final String state = jdbcTemplate.getJdbcOperations().queryForObject(
                "SELECT state FROM recurring_reservations WHERE recurring_reservation_id = ?", String.class, id);
        assertEquals(CONFIRMED, state);
    }
}
