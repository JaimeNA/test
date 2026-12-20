package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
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
import javax.persistence.Query;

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
 * The id pages of the listings are native SQL; the entity loads, writes, counts and bulk statements are plain
 * JPQL, exactly like {@code TokenJpaDao}/{@code TutorJpaDao}. Every query binds the id of the entity it
 * receives ({@code tutor.getId()}, {@code user.getUserId()}): the caller may hand over a detached copy.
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

    @PersistenceContext
    private EntityManager em;

    @Override
    public Reservation create(final Tutor tutor, final User student, final Language language,
                              final OffsetDateTime timeStart, final OffsetDateTime timeEnd,
                              final BigDecimal price, final String currency) {
        final Reservation reservation =
            new Reservation(tutor, student, language, timeStart, timeEnd, price, currency);
        em.persist(reservation);
        return reservation;
    }

    @Override
    public Optional<Reservation> findById(final long reservationId) {
        return Optional.ofNullable(em.find(Reservation.class, reservationId));
    }

    @Override
    public PageDTO<Reservation> findByStudent(final User student, final int page, final int pageSize) {
        final long studentId = student.getUserId();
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
    public PageDTO<Reservation> findByTutor(final User tutorUser, final int page, final int pageSize,
                                            final ReservationState stateFilter) {
        final long tutorId = tutorUser.getUserId();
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
    public int countPendingByTutorAndStudent(final Tutor tutor, final User student) {
        return (int) (long) (Long) em.createQuery(
                "SELECT COUNT(r) FROM Reservation r "
                + "WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId AND r.state = :pending")
                .setParameter("tutorId", tutor.getId())
                .setParameter("studentId", student.getUserId())
                .setParameter("pending", ReservationState.PENDING)
                .getSingleResult();
    }

    @Override
    public void delete(final Reservation reservation) {
        em.createQuery("DELETE FROM Reservation r WHERE r.reservationId = :reservationId")
                .setParameter("reservationId", reservation.getReservationId())
                .executeUpdate();
    }

    @Override
    public void deleteAll(final Collection<Reservation> reservations) {
        if (reservations.isEmpty()) {
            return;
        }
        em.createQuery("DELETE FROM Reservation r WHERE r.reservationId IN :ids")
                .setParameter("ids", idsOf(reservations))
                .executeUpdate();
    }

    private static List<Long> idsOf(final Collection<Reservation> reservations) {
        return reservations.stream().map(Reservation::getReservationId).collect(Collectors.toList());
    }

    @Override
    public int confirm(final Reservation reservation) {
        // Bulk UPDATE, not em.find + save: the WHERE clause re-checks the
        // state itself, which a load-then-save cannot do atomically against
        // a concurrent cancel or the stale-PENDING sweep.
        final int updated = em.createQuery(
                "UPDATE Reservation r SET r.state = :confirmed "
                + "WHERE r.reservationId = :reservationId AND r.state = :pending")
                .setParameter("confirmed", ReservationState.CONFIRMED)
                .setParameter("pending", ReservationState.PENDING)
                .setParameter("reservationId", reservation.getReservationId())
                .executeUpdate();
        // A bulk UPDATE bypasses the persistence context: without a refresh
        // the managed instance keeps PENDING, and the next dirty flush of
        // it (e.g. a class info change) writes PENDING back over the row.
        if (updated == 1 && em.contains(reservation)) {
            em.refresh(reservation);
        }
        return updated;
    }

    @Override
    public void updateClassInfo(final Reservation reservation, final String classInfo) {
        Optional.ofNullable(em.find(Reservation.class, reservation.getReservationId()))
                .ifPresent(managed -> managed.updateClassInfo(classInfo));
    }

    @Override
    public PageDTO<Reservation> findActiveByTutorBetween(final Tutor tutor, final OffsetDateTime from,
                                                         final OffsetDateTime to, final int page, final int pageSize) {
        final String where = activeByTutorBetweenWhereClause(to);
        final Number total = (Number) bindActiveByTutorBetweenParams(
                em.createNativeQuery("SELECT COUNT(*) FROM reservations " + where),
                tutor.getId(), from, to)
                .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = bindActiveByTutorBetweenParams(
                em.createNativeQuery("SELECT reservation_id FROM reservations " + where
                        + " ORDER BY time_start ASC, reservation_id ASC"),
                tutor.getId(), from, to)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());
        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    private static String activeByTutorBetweenWhereClause(final OffsetDateTime to) {
        final StringBuilder where = new StringBuilder(
                "WHERE tutor_id = :tutorId AND time_end > :from");
        if (to != null) {
            where.append(" AND time_start < :to");
        }
        return where.toString();
    }

    private static Query bindActiveByTutorBetweenParams(final Query query, final long tutorId,
                                                        final OffsetDateTime from, final OffsetDateTime to) {
        query.setParameter("tutorId", tutorId)
                .setParameter("from", from);
        if (to != null) {
            query.setParameter("to", to);
        }
        return query;
    }

    @Override
    public PageDTO<Reservation> findActiveByTutorFrom(final Tutor tutor, final OffsetDateTime from,
                                                      final int page, final int pageSize) {
        return findActiveByTutorBetween(tutor, from, null, page, pageSize);
    }

    @Override
    public PageDTO<Reservation> findByUserBetween(final User user, final OffsetDateTime from,
                                                  final OffsetDateTime to, final ReservationState state,
                                                  final CalendarRole role, final int page, final int pageSize) {
        final String where = userBetweenWhereClause(role, state);
        final Number total = (Number) bindUserBetweenParams(
                em.createNativeQuery("SELECT COUNT(*) FROM reservations " + where),
                user.getUserId(), from, to, state)
                .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = bindUserBetweenParams(
                em.createNativeQuery("SELECT reservation_id FROM reservations " + where
                        + " ORDER BY time_start ASC, reservation_id ASC"),
                user.getUserId(), from, to, state)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());
        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    private static String userBetweenWhereClause(final CalendarRole role, final ReservationState state) {
        final StringBuilder where = new StringBuilder(
                "WHERE time_start >= :from AND time_start < :to");
        if (role == CalendarRole.TUTOR) {
            where.append(" AND tutor_id = :userId");
        } else if (role == CalendarRole.STUDENT) {
            where.append(" AND student_id = :userId");
        } else {
            where.append(" AND (tutor_id = :userId OR student_id = :userId)");
        }
        if (state != null) {
            where.append(" AND state = :state");
        }
        return where.toString();
    }

    private static Query bindUserBetweenParams(final Query query, final long userId, final OffsetDateTime from,
                                               final OffsetDateTime to, final ReservationState state) {
        query.setParameter("from", from)
                .setParameter("to", to)
                .setParameter("userId", userId);
        if (state != null) {
            query.setParameter("state", state.name());
        }
        return query;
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
        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    @Override
    public void lockForBooking(final Tutor tutor) {
        // Tolerates an unknown tutor (no row to lock, no error): the service
        // still throws TutorNotFoundException from its own lookup right after.
        em.createNativeQuery(LOCK_TUTOR_FOR_BOOKING).setParameter("tutorId", tutor.getId()).getResultList();
    }

    @Override
    public boolean hasOverlappingReservation(final Tutor tutor, final OffsetDateTime timeStart,
                                             final OffsetDateTime timeEnd) {
        final long count = (Long) em.createQuery(
                "SELECT COUNT(r) FROM Reservation r WHERE r.tutor.id = :tutorId "
                + "AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart")
                .setParameter("tutorId", tutor.getId())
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
        return loadWithPeopleByIds(ids);
    }

    private List<Reservation> loadWithPeopleByIds(final List<Long> ids) {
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
    public void deleteClassRecordIfUpcoming(final Reservation reservation, final OffsetDateTime now) {
        deleteClassRecordsIfUpcoming(List.of(reservation), now);
    }

    @Override
    public void deleteClassRecordsIfUpcoming(final Collection<Reservation> reservations, final OffsetDateTime now) {
        if (reservations.isEmpty()) {
            return;
        }
        em.createQuery("DELETE FROM ClassRecord c WHERE c.reservationId IN :ids AND c.timeEnd > :now")
                .setParameter("ids", idsOf(reservations))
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
