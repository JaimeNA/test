package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.Query;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.OffsetDateTimeType;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;

/**
 * {@code reservations} and {@code class_records} stay native SQL only where
 * a listing joins a second table (1-to-1, so a single LIMIT/OFFSET query
 * already pages entities — see AGENTS.md's pagination rules): the id-level
 * writes, counts and bulk statements are plain JPQL, exactly like
 * {@code TokenJpaDao}/{@code TutorJpaDao}.
 *
 * {@code lockForBooking} reads {@code tutor_profiles}, a table
 * {@code TutorJpaDao} owns, directly — pre-existing in the JDBC version this
 * replaces, translated as-is rather than reassigned as part of this
 * migration.
 */
@Repository
public class ReservationJpaDao implements ReservationDao {

    private static final String LOCK_TUTOR_FOR_BOOKING =
            "SELECT tutor_id FROM tutor_profiles WHERE tutor_id = :tutorId FOR UPDATE";

    // "r." prefix on every reservation column: both queries below join
    // "users" under a second alias, so the reservation columns need to be
    // disambiguated from that second table too. Single query, not 1 + 1: the
    // join is 1-to-1 (one reservation, one counterpart user), so LIMIT/OFFSET
    // here already pages entities, not rows.
    private static final String SELECT_BY_STUDENT_ID_WITH_TUTOR_NAME =
            "SELECT r.reservation_id, r.tutor_id, r.student_id, r.language_code, r.availability_id, "
            + "r.time_start, r.time_end, r.state, r.price, r.currency, r.created_at, r.cancelled_at, "
            + "t.name AS counterpart_name, t.email AS counterpart_email "
            + "FROM reservations r JOIN users t ON t.user_id = r.tutor_id "
            + "WHERE r.student_id = :studentId "
            + "ORDER BY r.time_start DESC, r.reservation_id DESC "
            + "LIMIT :limit OFFSET :offset";

    private static final String SELECT_BY_TUTOR_ID_WITH_STUDENT_NAME =
            "SELECT r.reservation_id, r.tutor_id, r.student_id, r.language_code, r.availability_id, "
            + "r.time_start, r.time_end, r.state, r.price, r.currency, r.created_at, r.cancelled_at, "
            + "s.name AS counterpart_name, s.email AS counterpart_email "
            + "FROM reservations r JOIN users s ON s.user_id = r.student_id "
            + "WHERE r.tutor_id = :tutorId";

    private static final String ORDER_LIMIT_OFFSET =
            " ORDER BY r.time_start DESC, r.reservation_id DESC LIMIT :limit OFFSET :offset";

    @PersistenceContext
    private EntityManager em;

    @Override
    public Reservation create(final Tutor tutor, final User student, final Language language,
                              final Long availabilityId, final OffsetDateTime timeStart,
                              final OffsetDateTime timeEnd, final BigDecimal price,
                              final String currency) {
        final Reservation reservation =
            new Reservation(tutor, student, language, availabilityId, timeStart, timeEnd, price, currency);
        em.persist(reservation);
        return reservation;
    }

    @Override
    public Optional<Reservation> findById(final long reservationId) {
        return Optional.ofNullable(em.find(Reservation.class, reservationId));
    }

    @Override
    public PageDTO<Reservation> findByStudentId(final long studentId, final int page, final int pageSize) {
        final Number total = (Number) em.createNativeQuery("""
                SELECT COUNT(*)
                FROM reservations
                WHERE student_id = :studentId
                """)
            .setParameter("studentId", studentId)
            .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = em.createNativeQuery("""
                SELECT reservation_id
                FROM reservations
                WHERE student_id = :studentId
                ORDER BY time_start DESC, reservation_id DESC
                """)
            .setParameter("studentId", studentId)
            .setFirstResult((page - 1) * pageSize)
            .setMaxResults(pageSize)
            .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());

        // +1: load the entities with the tutor, its user and its languages fetched, restore order via map
        final Map<Long, Reservation> byId = em.createQuery("""
                SELECT DISTINCT r FROM Reservation r
                JOIN FETCH r.tutor t
                JOIN FETCH t.user
                LEFT JOIN FETCH t.languages
                WHERE r.reservationId IN :ids
                """, Reservation.class)
            .setParameter("ids", ids)
            .getResultList()
            .stream()
            .collect(Collectors.toMap(Reservation::getReservationId, Function.identity()));

        final List<Reservation> items = ids.stream()
            .map(byId::get)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public PageDTO<Reservation> findByTutorId(final long tutorId, final int page, final int pageSize,
                                            final ReservationState stateFilter) {
        final String stateClause = stateFilter != null ? " AND state = :state" : "";

        final Query countQuery = em.createNativeQuery(
                "SELECT COUNT(*) FROM reservations WHERE tutor_id = :tutorId" + stateClause)
            .setParameter("tutorId", tutorId);
        if (stateFilter != null) {
            countQuery.setParameter("state", stateFilter.name());
        }
        final Number total = (Number) countQuery.getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        final Query idsQuery = em.createNativeQuery(
                "SELECT reservation_id FROM reservations WHERE tutor_id = :tutorId" + stateClause
                    + " ORDER BY time_start DESC, reservation_id DESC")
            .setParameter("tutorId", tutorId)
            .setFirstResult((page - 1) * pageSize)
            .setMaxResults(pageSize);
        if (stateFilter != null) {
            idsQuery.setParameter("state", stateFilter.name());
        }
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = idsQuery.getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());

        // +1: load the entities with the student and the languages they study fetched, restore order via map
        final Map<Long, Reservation> byId = em.createQuery("""
                SELECT DISTINCT r FROM Reservation r
                JOIN FETCH r.student s
                LEFT JOIN FETCH s.languages
                WHERE r.reservationId IN :ids
                """, Reservation.class)
            .setParameter("ids", ids)
            .getResultList()
            .stream()
            .collect(Collectors.toMap(Reservation::getReservationId, Function.identity()));

        final List<Reservation> items = ids.stream()
            .map(byId::get)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public int countByStudentId(final long studentId) {
        return count("SELECT COUNT(r) FROM Reservation r WHERE r.student.userId = :studentId", "studentId", studentId);
    }

    @Override
    public int countByTutorId(final long tutorId, final ReservationState stateFilter) {
        final String jpql = "SELECT COUNT(r) FROM Reservation r WHERE r.tutor.id = :tutorId"
                + (stateFilter != null ? " AND r.state = :state" : "");
        final TypedQuery<Long> query = em.createQuery(jpql, Long.class).setParameter("tutorId", tutorId);
        if (stateFilter != null) {
            query.setParameter("state", stateFilter);
        }
        return query.getSingleResult().intValue();
    }

    @Override
    public int countPendingByTutorAndStudent(final long tutorId, final long studentId) {
        return (int) (long) (Long) em.createQuery(
                "SELECT COUNT(r) FROM Reservation r "
                + "WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId AND r.state = :pending")
                .setParameter("tutorId", tutorId)
                .setParameter("studentId", studentId)
                .setParameter("pending", ReservationState.PENDING)
                .getSingleResult();
    }

    private int count(final String jpql, final String param, final long value) {
        return ((Long) em.createQuery(jpql).setParameter(param, value).getSingleResult()).intValue();
    }

    @Override
    public void delete(final long reservationId) {
        em.createQuery("DELETE FROM Reservation r WHERE r.reservationId = :reservationId")
                .setParameter("reservationId", reservationId)
                .executeUpdate();
    }

    @Override
    public int confirm(final long reservationId) {
        // Bulk UPDATE, not em.find + save: the WHERE clause re-checks the
        // state itself, which a load-then-save cannot do atomically against
        // a concurrent cancel or the stale-PENDING sweep.
        return em.createQuery(
                "UPDATE Reservation r SET r.state = :confirmed "
                + "WHERE r.reservationId = :reservationId AND r.state = :pending")
                .setParameter("confirmed", ReservationState.CONFIRMED)
                .setParameter("pending", ReservationState.PENDING)
                .setParameter("reservationId", reservationId)
                .executeUpdate();
    }

    @Override
    public List<Reservation> findActiveByTutorIdBetween(final long tutorId, final OffsetDateTime from,
                                                         final OffsetDateTime to) {
        final StringBuilder jpql = new StringBuilder(
                "SELECT r FROM Reservation r "
                + "JOIN FETCH r.tutor t "
                + "JOIN FETCH t.user "
                + "JOIN FETCH r.student "
                + "WHERE r.tutor.id = :tutorId AND r.state IN :states AND r.timeEnd > :from");
        if (to != null) {
            jpql.append(" AND r.timeStart < :to");
        }
        jpql.append(" ORDER BY r.timeStart ASC, r.reservationId ASC");

        final TypedQuery<Reservation> query = em.createQuery(jpql.toString(), Reservation.class)
                .setParameter("tutorId", tutorId)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .setParameter("from", from);
        if (to != null) {
            query.setParameter("to", to);
        }
        return query.getResultList();
    }

    @Override
    public List<Reservation> findActiveByTutorIdFrom(final long tutorId, final OffsetDateTime from) {
        return findActiveByTutorIdBetween(tutorId, from, null);
    }

    @Override
    public List<Reservation> findByUserBetween(final User user, final OffsetDateTime from,
                                               final OffsetDateTime to, final ReservationState state,
                                               final CalendarRole role) {
        final StringBuilder jpql = new StringBuilder(
                "SELECT r FROM Reservation r "
                + "JOIN FETCH r.tutor t "
                + "JOIN FETCH t.user "
                + "JOIN FETCH r.student s "
                + "WHERE r.timeStart >= :from AND r.timeStart < :to AND r.state IN :states");
        if (role == CalendarRole.TUTOR) {
            jpql.append(" AND t.id = :userId");
        } else if (role == CalendarRole.STUDENT) {
            jpql.append(" AND s.userId = :userId");
        } else {
            jpql.append(" AND (t.id = :userId OR s.userId = :userId)");
        }
        if (state != null) {
            jpql.append(" AND r.state = :state");
        }
        jpql.append(" ORDER BY r.timeStart ASC, r.reservationId ASC");

        final TypedQuery<Reservation> query = em.createQuery(jpql.toString(), Reservation.class)
                .setParameter("from", from)
                .setParameter("to", to)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .setParameter("userId", user.getUserId());
        if (state != null) {
            query.setParameter("state", state);
        }
        return query.getResultList();
    }

    @Override
    public PageDTO<Reservation> findConfirmedBetween(final OffsetDateTime from,
                                                        final OffsetDateTime to, final int page, final int pageSize) {
        final Number total = (Number) em.createNativeQuery("""
            SELECT COUNT(*)
            FROM reservations
            WHERE state = 'CONFIRMED'
              AND time_start >= :from AND time_start < :to
            """)
            .setParameter("from", from)
            .setParameter("to", to)
            .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = em.createNativeQuery("""
                SELECT reservation_id
                FROM reservations
                WHERE state = 'CONFIRMED'
                AND time_start >= :from AND time_start < :to
                ORDER BY time_start, reservation_id
                """)
                .setParameter("from", from)
                .setParameter("to", to)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).toList();

        // +1: load the entities, restore order via map
        final Map<Long, Reservation> byId = em.createQuery("""
                        SELECT r FROM Reservation r
                        JOIN FETCH r.tutor t
                        JOIN FETCH t.user
                        JOIN FETCH r.student
                        WHERE r.id IN :ids
                        """, Reservation.class)
                .setParameter("ids", ids)
                .getResultStream()
                .collect(Collectors.toMap(Reservation::getReservationId, Function.identity()));

        final List<Reservation> items = ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .toList();

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public void lockForBooking(final long tutorId) {
        // Tolerates an unknown tutor (no row to lock, no error): the service
        // still throws TutorNotFoundException from its own lookup right after.
        em.createNativeQuery(LOCK_TUTOR_FOR_BOOKING).setParameter("tutorId", tutorId).getResultList();
    }

    @Override
    public boolean hasOverlappingReservation(final long tutorId, final OffsetDateTime timeStart,
                                             final OffsetDateTime timeEnd) {
        final long count = (Long) em.createQuery(
                "SELECT COUNT(r) FROM Reservation r WHERE r.tutor.id = :tutorId AND r.state <> :cancelled "
                + "AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart")
                .setParameter("tutorId", tutorId)
                .setParameter("cancelled", ReservationState.CANCELLED)
                .setParameter("timeStart", timeStart)
                .setParameter("timeEnd", timeEnd)
                .getSingleResult();
        return count > 0;
    }

    @Override
    public int expireStalePendingReservations(final OffsetDateTime cutoff) {
        return em.createQuery("DELETE FROM Reservation r WHERE r.state = :pending AND r.createdAt < :cutoff")
                .setParameter("pending", ReservationState.PENDING)
                .setParameter("cutoff", cutoff)
                .executeUpdate();
    }

    @Override
    public List<Reservation> findStalePending(final OffsetDateTime cutoff) {
        // 1: the ids, locked and without joins. A FOR UPDATE over a JOIN FETCH
        // would also lock tutor_profiles and users, in the opposite order to
        // createReservation / lockForBooking, and block unrelated profile writes.
        final List<Long> ids = em.createQuery(
                "SELECT r.reservationId FROM Reservation r WHERE r.state = :pending AND r.createdAt < :cutoff "
                + "ORDER BY r.reservationId", Long.class)
                .setParameter("pending", ReservationState.PENDING)
                .setParameter("cutoff", cutoff)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();

        if (ids.isEmpty()) {
            return List.of();
        }

        // +1: the entities with their people, no lock (step 1 already holds the rows).
        final Map<Long, Reservation> byId = em.createQuery("""
                SELECT r FROM Reservation r
                JOIN FETCH r.tutor t
                JOIN FETCH t.user
                JOIN FETCH r.student
                WHERE r.reservationId IN :ids
                """, Reservation.class)
                .setParameter("ids", ids)
                .getResultStream()
                .collect(Collectors.toMap(Reservation::getReservationId, Function.identity()));

        return ids.stream().map(byId::get).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public void recordClass(final Reservation reservation) {
        em.persist(new ClassRecord(reservation));
    }

    @Override
    public List<ClassRecord> findCompletedAwaitingReviewPrompt(final OffsetDateTime now, final int limit) {
        // 1: the ids, locked and without joins (same reason as findStalePending).
        final List<Long> ids = em.createQuery(
                "SELECT c.reservationId FROM ClassRecord c WHERE c.reviewPromptedAt IS NULL AND c.timeEnd <= :now "
                + "ORDER BY c.timeEnd, c.reservationId", Long.class)
                .setParameter("now", now)
                .setMaxResults(limit)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();

        if (ids.isEmpty()) {
            return List.of();
        }

        // +1: the entities with tutor and student, restore order via map.
        final Map<Long, ClassRecord> byId = em.createQuery("""
                SELECT c FROM ClassRecord c
                JOIN FETCH c.tutor
                JOIN FETCH c.student
                WHERE c.reservationId IN :ids
                """, ClassRecord.class)
                .setParameter("ids", ids)
                .getResultStream()
                .collect(Collectors.toMap(ClassRecord::getReservationId, Function.identity()));

        return ids.stream().map(byId::get).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public void markReviewPrompted(final Collection<ClassRecord> records, final OffsetDateTime now) {
        if (records.isEmpty()) {
            return;
        }
        final List<Long> ids = records.stream().map(ClassRecord::getReservationId).collect(Collectors.toList());
        em.createQuery("UPDATE ClassRecord c SET c.reviewPromptedAt = :now WHERE c.reservationId IN :ids")
                .setParameter("now", now)
                .setParameter("ids", ids)
                .executeUpdate();
    }

    @Override
    public void deleteClassRecordIfUpcoming(final long reservationId, final OffsetDateTime now) {
        em.createQuery("DELETE FROM ClassRecord c WHERE c.reservationId = :reservationId AND c.timeEnd > :now")
                .setParameter("reservationId", reservationId)
                .setParameter("now", now)
                .executeUpdate();
    }

    @Override
    public boolean hasCompletedClass(final long studentId, final long tutorId, final OffsetDateTime now) {
        final long count = (Long) em.createQuery(
                "SELECT COUNT(c) FROM ClassRecord c "
                + "WHERE c.student.userId = :studentId AND c.tutor.userId = :tutorId AND c.timeEnd <= :now")
                .setParameter("studentId", studentId)
                .setParameter("tutorId", tutorId)
                .setParameter("now", now)
                .getSingleResult();
        return count > 0;
    }
}
