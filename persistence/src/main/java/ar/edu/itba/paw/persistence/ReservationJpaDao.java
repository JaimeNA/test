package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.ReservationSearchCriteriaDTO;

/**
 * Persistence implementation for {@link Reservation} and {@link ClassRecord}.
 * Listings, counts and writes use pure JPQL; only
 * the recurring-vs-single UTC overlap checks use native SQL so date/time
 * arithmetic stays portable across PostgreSQL and HSQLDB ({@code sql.syntax_pgs=true}).
 */
@Repository
public class ReservationJpaDao implements ReservationDao {

    // Portable UTC date/weekday/time overlap predicate (verified on PostgreSQL 16 and HSQLDB 2.x).
    // 2000-01-03 is a Monday, so MOD(date - DATE '2000-01-03', 7) matches weekday 0=Mon..6=Sun.
    private static final String UTC_START_DATE =
            "CAST(r.time_start AT TIME ZONE INTERVAL '0:00' HOUR TO MINUTE AS DATE)";
    private static final String UTC_END_DATE =
            "CAST(r.time_end AT TIME ZONE INTERVAL '0:00' HOUR TO MINUTE AS DATE)";
    private static final String UTC_START_TIME =
            "CAST(r.time_start AT TIME ZONE INTERVAL '0:00' HOUR TO MINUTE AS TIME)";
    private static final String UTC_END_TIME =
            "CAST(r.time_end AT TIME ZONE INTERVAL '0:00' HOUR TO MINUTE AS TIME)";
    private static final String UTC_WEEKDAY =
            "MOD(CAST((" + UTC_START_DATE + " - DATE '2000-01-03') AS INTEGER), 7)";

    private static final String CONFLICT_WITH_SERIES_SQL =
            "SELECT r.reservation_id FROM reservations r "
            + "WHERE r.tutor_id = :tutorId "
            + "AND " + UTC_START_DATE + " >= :firstClassDate "
            + "AND " + UTC_WEEKDAY + " = :weekday "
            + "AND " + UTC_START_TIME + " < :seriesEnd "
            + "AND (" + UTC_END_DATE + " > " + UTC_START_DATE + " OR " + UTC_END_TIME + " > :seriesStart) "
            + "ORDER BY r.time_start ASC, r.reservation_id ASC";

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
    public PageDTO<Reservation> search(final ReservationSearchCriteriaDTO criteria, final int page,
                                       final int pageSize) {
        final String where = searchWhereClause(criteria);
        final Long total = bindSearchParams(
                em.createQuery("SELECT COUNT(r) FROM Reservation r" + where, Long.class), criteria)
                .getSingleResult();

        // The page comes from the request: an offset past an int is past the last page, not an overflow.
        final long offset = (long) (page - 1) * pageSize;
        if (offset >= total) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }
        final List<Long> ids = bindSearchParams(
                em.createQuery("SELECT r.reservationId FROM Reservation r" + where
                        + " ORDER BY r.timeStart DESC, r.reservationId DESC", Long.class), criteria)
                .setFirstResult((int) offset)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }
        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    /** The one WHERE of both the count and the page, so they can never filter differently. */
    private static String searchWhereClause(final ReservationSearchCriteriaDTO criteria) {
        final List<String> clauses = new ArrayList<>();
        if (criteria.getStudentId() != null) {
            clauses.add("r.student.userId = :studentId");
        }
        if (criteria.getTutorId() != null) {
            clauses.add("r.tutor.id = :tutorId");
        }
        if (criteria.getState() != null) {
            clauses.add("r.state = :state");
        }
        if (criteria.getFrom() != null) {
            clauses.add("r.timeStart >= :from");
        }
        if (criteria.getTo() != null) {
            clauses.add("r.timeStart < :to");
        }
        return clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
    }

    private static <T> TypedQuery<T> bindSearchParams(final TypedQuery<T> query,
                                                      final ReservationSearchCriteriaDTO criteria) {
        if (criteria.getStudentId() != null) {
            query.setParameter("studentId", criteria.getStudentId());
        }
        if (criteria.getTutorId() != null) {
            query.setParameter("tutorId", criteria.getTutorId());
        }
        if (criteria.getState() != null) {
            query.setParameter("state", criteria.getState());
        }
        if (criteria.getFrom() != null) {
            query.setParameter("from", criteria.getFrom());
        }
        if (criteria.getTo() != null) {
            query.setParameter("to", criteria.getTo());
        }
        return query;
    }

    @Override
    public PageDTO<Reservation> findByStudent(final User student, final int page, final int pageSize) {
        final long studentId = student.getUserId();
        final Long total = em.createQuery(
                "SELECT COUNT(r) FROM Reservation r WHERE r.student.userId = :studentId", Long.class)
                .setParameter("studentId", studentId)
                .getSingleResult();

        final List<Long> ids = em.createQuery(
                "SELECT r.reservationId FROM Reservation r WHERE r.student.userId = :studentId "
                + "ORDER BY r.timeStart DESC, r.reservationId DESC", Long.class)
                .setParameter("studentId", studentId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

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
        final String stateClause = stateFilter != null ? " AND r.state = :state" : "";

        final TypedQuery<Long> countQuery = em.createQuery(
                "SELECT COUNT(r) FROM Reservation r WHERE r.tutor.id = :tutorId" + stateClause, Long.class)
                .setParameter("tutorId", tutorId);
        final TypedQuery<Long> idsQuery = em.createQuery(
                "SELECT r.reservationId FROM Reservation r WHERE r.tutor.id = :tutorId" + stateClause
                + " ORDER BY r.timeStart DESC, r.reservationId DESC", Long.class)
                .setParameter("tutorId", tutorId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize);
        if (stateFilter != null) {
            countQuery.setParameter("state", stateFilter);
            idsQuery.setParameter("state", stateFilter);
        }

        final Long total = countQuery.getSingleResult();
        final List<Long> ids = idsQuery.getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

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
        return em.createQuery(
                "SELECT COUNT(r) FROM Reservation r "
                + "WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId AND r.state = :pending", Long.class)
                .setParameter("tutorId", tutor.getId())
                .setParameter("studentId", student.getUserId())
                .setParameter("pending", ReservationState.PENDING)
                .getSingleResult()
                .intValue();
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

    @Override
    public int deleteAllByTutor(final Tutor tutor) {
        return em.createQuery("DELETE FROM Reservation r WHERE r.tutor.id = :tutorId")
                .setParameter("tutorId", tutor.getId())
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
        final Long total = bindActiveByTutorBetweenParams(
                em.createQuery("SELECT COUNT(r) FROM Reservation r " + where, Long.class),
                tutor.getId(), from, to)
                .getSingleResult();

        final List<Long> ids = bindActiveByTutorBetweenParams(
                em.createQuery("SELECT r.reservationId FROM Reservation r " + where
                        + " ORDER BY r.timeStart ASC, r.reservationId ASC", Long.class),
                tutor.getId(), from, to)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    @Override
    public List<Reservation> findActiveByTutorBetween(final Tutor tutor, final OffsetDateTime from,
                                                      final OffsetDateTime to) {
        final String where = activeByTutorBetweenWhereClause(to);
        final List<Long> ids = bindActiveByTutorBetweenParams(
                em.createQuery("SELECT r.reservationId FROM Reservation r " + where
                        + " ORDER BY r.timeStart ASC, r.reservationId ASC", Long.class),
                tutor.getId(), from, to)
                .getResultList();

        if (ids.isEmpty()) {
            return List.of();
        }
        return loadWithPeopleByIds(ids);
    }

    private static String activeByTutorBetweenWhereClause(final OffsetDateTime to) {
        final StringBuilder where = new StringBuilder(
                "WHERE r.tutor.id = :tutorId AND r.timeEnd > :from");
        if (to != null) {
            where.append(" AND r.timeStart < :to");
        }
        return where.toString();
    }

    private static <T> TypedQuery<T> bindActiveByTutorBetweenParams(final TypedQuery<T> query, final long tutorId,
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
        final Long total = bindUserBetweenParams(
                em.createQuery("SELECT COUNT(r) FROM Reservation r " + where, Long.class),
                user.getUserId(), from, to, state)
                .getSingleResult();

        final List<Long> ids = bindUserBetweenParams(
                em.createQuery("SELECT r.reservationId FROM Reservation r " + where
                        + " ORDER BY r.timeStart ASC, r.reservationId ASC", Long.class),
                user.getUserId(), from, to, state)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    @Override
    public List<Reservation> findByUserBetween(final User user, final OffsetDateTime from,
                                               final OffsetDateTime to, final ReservationState state,
                                               final CalendarRole role) {
        final String where = userBetweenWhereClause(role, state);
        final List<Long> ids = bindUserBetweenParams(
                em.createQuery("SELECT r.reservationId FROM Reservation r " + where
                        + " ORDER BY r.timeStart ASC, r.reservationId ASC", Long.class),
                user.getUserId(), from, to, state)
                .getResultList();

        if (ids.isEmpty()) {
            return List.of();
        }
        return loadWithPeopleByIds(ids);
    }

    private static String userBetweenWhereClause(final CalendarRole role, final ReservationState state) {
        final StringBuilder where = new StringBuilder(
                "WHERE r.timeStart >= :from AND r.timeStart < :to");
        if (role == CalendarRole.TUTOR) {
            where.append(" AND r.tutor.id = :userId");
        } else if (role == CalendarRole.STUDENT) {
            where.append(" AND r.student.userId = :userId");
        } else {
            where.append(" AND (r.tutor.id = :userId OR r.student.userId = :userId)");
        }
        if (state != null) {
            where.append(" AND r.state = :state");
        }
        return where.toString();
    }

    private static <T> TypedQuery<T> bindUserBetweenParams(final TypedQuery<T> query, final long userId,
                                                           final OffsetDateTime from, final OffsetDateTime to,
                                                           final ReservationState state) {
        query.setParameter("from", from)
                .setParameter("to", to)
                .setParameter("userId", userId);
        if (state != null) {
            query.setParameter("state", state);
        }
        return query;
    }

    @Override
    public List<Reservation> findConflictingWithSeries(final RecurringReservation series) {
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = em.createNativeQuery(CONFLICT_WITH_SERIES_SQL)
                .setParameter("tutorId", series.getTutor().getId())
                .setParameter("firstClassDate", series.getFirstClassDate())
                .setParameter("weekday", series.getWeekday())
                .setParameter("seriesStart", series.getTimeStart())
                .setParameter("seriesEnd", series.getTimeEnd())
                .getResultList();

        if (rawIds.isEmpty()) {
            return List.of();
        }
        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());
        return loadWithPeopleByIds(ids);
    }

    @Override
    public Map<Long, List<Reservation>> findPendingRecurringConflicts(final User tutorUser,
                                                                      final OffsetDateTime until) {
        final StringBuilder sql = new StringBuilder(
                "SELECT rr.recurring_reservation_id, r.reservation_id "
                + "FROM recurring_reservations rr "
                + "JOIN reservations r ON r.tutor_id = rr.tutor_id "
                + "WHERE rr.tutor_id = :tutorId "
                + "AND rr.state = 'PENDING' ");
        final LocalDate firstClassOnOrBefore = until == null
                ? null
                : until.withOffsetSameInstant(ZoneOffset.UTC).toLocalDate();
        if (firstClassOnOrBefore != null) {
            sql.append("AND rr.first_class_date <= :firstClassOnOrBefore ");
        }
        if (until != null) {
            sql.append("AND r.time_start < :until ");
        }
        sql.append("AND ").append(UTC_START_DATE).append(" >= rr.first_class_date ")
                .append("AND ").append(UTC_WEEKDAY).append(" = rr.weekday ")
                .append("AND ").append(UTC_START_TIME).append(" < rr.time_end ")
                .append("AND (").append(UTC_END_DATE).append(" > ").append(UTC_START_DATE)
                .append(" OR ").append(UTC_END_TIME).append(" > rr.time_start) ")
                .append("ORDER BY rr.recurring_reservation_id ASC, r.time_start ASC, r.reservation_id ASC");

        final var query = em.createNativeQuery(sql.toString())
                .setParameter("tutorId", tutorUser.getUserId());
        if (firstClassOnOrBefore != null) {
            query.setParameter("firstClassOnOrBefore", firstClassOnOrBefore);
        }
        if (until != null) {
            query.setParameter("until", until);
        }

        @SuppressWarnings("unchecked")
        final List<Object[]> rows = query.getResultList();
        if (rows.isEmpty()) {
            return Collections.emptyMap();
        }

        final Set<Long> reservationIds = new LinkedHashSet<>();
        for (final Object[] row : rows) {
            reservationIds.add(((Number) row[1]).longValue());
        }
        final Map<Long, Reservation> byId = loadWithPeopleByIds(new ArrayList<>(reservationIds)).stream()
                .collect(Collectors.toMap(Reservation::getReservationId, Function.identity()));

        final Map<Long, List<Reservation>> grouped = new LinkedHashMap<>();
        for (final Object[] row : rows) {
            final long recurringId = ((Number) row[0]).longValue();
            final Reservation reservation = byId.get(((Number) row[1]).longValue());
            if (reservation != null) {
                grouped.computeIfAbsent(recurringId, k -> new ArrayList<>()).add(reservation);
            }
        }
        return grouped;
    }

    @Override
    public PageDTO<Reservation> findConfirmedBetween(final OffsetDateTime from,
                                                     final OffsetDateTime to, final int page, final int pageSize) {
        final Long total = em.createQuery(
                "SELECT COUNT(r) FROM Reservation r WHERE r.state = :confirmed "
                + "AND r.timeStart >= :from AND r.timeStart < :to", Long.class)
                .setParameter("confirmed", ReservationState.CONFIRMED)
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();

        final List<Long> ids = em.createQuery(
                "SELECT r.reservationId FROM Reservation r WHERE r.state = :confirmed "
                + "AND r.timeStart >= :from AND r.timeStart < :to "
                + "ORDER BY r.timeStart ASC, r.reservationId ASC", Long.class)
                .setParameter("confirmed", ReservationState.CONFIRMED)
                .setParameter("from", from)
                .setParameter("to", to)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    @Override
    public boolean hasOverlappingReservation(final Tutor tutor, final OffsetDateTime timeStart,
                                             final OffsetDateTime timeEnd) {
        final long count = em.createQuery(
                "SELECT COUNT(r) FROM Reservation r WHERE r.tutor.id = :tutorId "
                + "AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart", Long.class)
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
        // the booking lock (TutorDao.findByIdForUpdate), and block unrelated profile writes.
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
        final long count = em.createQuery(
                "SELECT COUNT(c) FROM ClassRecord c "
                + "WHERE c.student.userId = :studentId AND c.tutor.userId = :tutorId AND c.timeEnd <= :now", Long.class)
                .setParameter("studentId", studentId)
                .setParameter("tutorId", tutorId)
                .setParameter("now", now)
                .getSingleResult();
        return count > 0;
    }
}
