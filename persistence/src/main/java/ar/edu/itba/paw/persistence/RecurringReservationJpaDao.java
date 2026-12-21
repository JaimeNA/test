package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;

@Repository
public class RecurringReservationJpaDao implements RecurringReservationDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public RecurringReservation create(
            final Tutor tutor,
            final User student,
            final Language language,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final LocalDate firstClassDate,
            final BigDecimal price,
            final String currency
    ) {
        final RecurringReservation recurringReservation = new RecurringReservation(
                tutor, student, language, weekday, timeStart, timeEnd, firstClassDate, price, currency);
        em.persist(recurringReservation);
        return recurringReservation;
    }

    @Override
    public Optional<RecurringReservation> findById(final long recurringReservationId) {
        return Optional.ofNullable(em.find(RecurringReservation.class, recurringReservationId));
    }

    @Override
    public PageDTO<RecurringReservation> findActiveByTutor(final Tutor tutor, final int page, final int pageSize) {
        return findActive(tutor.getId(), CalendarRole.TUTOR, null, null, page, pageSize);
    }

    @Override
    public List<RecurringReservation> findActiveByTutor(final Tutor tutor) {
        return findActiveList(tutor.getId(), CalendarRole.TUTOR, null, null);
    }

    @Override
    public PageDTO<RecurringReservation> findActiveByUser(final User user, final CalendarRole role,
                                                          final ReservationState state,
                                                          final LocalDate firstClassOnOrBefore,
                                                          final int page, final int pageSize) {
        return findActive(user.getUserId(), role, state, firstClassOnOrBefore, page, pageSize);
    }

    @Override
    public List<RecurringReservation> findActiveByUser(final User user, final CalendarRole role,
                                                       final ReservationState state,
                                                       final LocalDate firstClassOnOrBefore) {
        return findActiveList(user.getUserId(), role, state, firstClassOnOrBefore);
    }

    private PageDTO<RecurringReservation> findActive(final long userId, final CalendarRole role,
                                                     final ReservationState state,
                                                     final LocalDate firstClassOnOrBefore,
                                                     final int page, final int pageSize) {
        final String where = activeByUserWhereClause(role, state, firstClassOnOrBefore);
        final Long total = bindActiveByUserParams(
                em.createQuery("SELECT COUNT(r) FROM RecurringReservation r " + where, Long.class),
                userId, state, firstClassOnOrBefore)
                .getSingleResult();

        final List<Long> ids = bindActiveByUserParams(
                em.createQuery("SELECT r.recurringReservationId FROM RecurringReservation r " + where
                        + " ORDER BY r.weekday ASC, r.timeStart ASC, r.recurringReservationId ASC", Long.class),
                userId, state, firstClassOnOrBefore)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    private List<RecurringReservation> findActiveList(final long userId, final CalendarRole role,
                                                      final ReservationState state,
                                                      final LocalDate firstClassOnOrBefore) {
        final String where = activeByUserWhereClause(role, state, firstClassOnOrBefore);
        final List<Long> ids = bindActiveByUserParams(
                em.createQuery("SELECT r.recurringReservationId FROM RecurringReservation r " + where
                        + " ORDER BY r.weekday ASC, r.timeStart ASC, r.recurringReservationId ASC", Long.class),
                userId, state, firstClassOnOrBefore)
                .getResultList();

        if (ids.isEmpty()) {
            return List.of();
        }
        return loadWithPeopleByIds(ids);
    }

    private static String activeByUserWhereClause(final CalendarRole role, final ReservationState state,
                                                  final LocalDate firstClassOnOrBefore) {
        final StringBuilder where = new StringBuilder();
        if (role == CalendarRole.TUTOR) {
            where.append("WHERE r.tutor.id = :userId");
        } else if (role == CalendarRole.STUDENT) {
            where.append("WHERE r.student.userId = :userId");
        } else {
            where.append("WHERE (r.tutor.id = :userId OR r.student.userId = :userId)");
        }
        if (firstClassOnOrBefore != null) {
            where.append(" AND r.firstClassDate <= :firstClassOnOrBefore");
        }
        if (state != null) {
            where.append(" AND r.state = :state");
        }
        return where.toString();
    }

    private static <T> TypedQuery<T> bindActiveByUserParams(final TypedQuery<T> query, final long userId,
                                                            final ReservationState state,
                                                            final LocalDate firstClassOnOrBefore) {
        query.setParameter("userId", userId);
        if (firstClassOnOrBefore != null) {
            query.setParameter("firstClassOnOrBefore", firstClassOnOrBefore);
        }
        if (state != null) {
            query.setParameter("state", state);
        }
        return query;
    }

    @Override
    public PageDTO<RecurringReservation> findConfirmedInWeekday(final short weekday, final int page, final int pageSize) {
        return findConfirmedInWeekday(weekday, null, page, pageSize);
    }

    @Override
    public PageDTO<RecurringReservation> findConfirmedInWeekday(final short weekday, final LocalDate date,
                                                                final int page, final int pageSize) {
        final String dateClause = date != null ? " AND r.firstClassDate <= :date" : "";
        final TypedQuery<Long> countQuery = em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.state = :confirmed AND r.weekday = :weekday"
                + dateClause, Long.class)
                .setParameter("confirmed", ReservationState.CONFIRMED)
                .setParameter("weekday", weekday);
        final TypedQuery<Long> idsQuery = em.createQuery(
                "SELECT r.recurringReservationId FROM RecurringReservation r "
                + "WHERE r.state = :confirmed AND r.weekday = :weekday" + dateClause
                + " ORDER BY r.timeStart ASC, r.recurringReservationId ASC", Long.class)
                .setParameter("confirmed", ReservationState.CONFIRMED)
                .setParameter("weekday", weekday);
        if (date != null) {
            countQuery.setParameter("date", date);
            idsQuery.setParameter("date", date);
        }

        final Long total = countQuery.getSingleResult();
        final List<Long> ids = idsQuery
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    private List<RecurringReservation> loadWithPeopleByIds(final List<Long> ids) {
        final Map<Long, RecurringReservation> byId = em.createQuery("""
                SELECT r FROM RecurringReservation r
                JOIN FETCH r.tutor t
                JOIN FETCH t.user
                JOIN FETCH r.student
                WHERE r.recurringReservationId IN :ids
                """, RecurringReservation.class)
                .setParameter("ids", ids)
                .getResultStream()
                .collect(Collectors.toMap(RecurringReservation::getRecurringReservationId, Function.identity()));

        return ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public boolean hasOverlappingReservation(final Tutor tutor, final short weekday,
                                             final LocalTime timeStart, final LocalTime timeEnd) {
        final long count = em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutor.id = :tutorId AND r.weekday = :weekday "
                + "AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart", Long.class)
                .setParameter("tutorId", tutor.getId())
                .setParameter("weekday", weekday)
                .setParameter("timeStart", timeStart)
                .setParameter("timeEnd", timeEnd)
                .getSingleResult();
        return count > 0;
    }

    @Override
    public boolean hasOverlappingReservationOnDate(final Tutor tutor, final LocalDate date, final short weekday,
                                                   final LocalTime timeStart, final LocalTime timeEnd) {
        final long count = em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutor.id = :tutorId AND r.weekday = :weekday "
                + "AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart "
                + "AND r.firstClassDate <= :date", Long.class)
                .setParameter("tutorId", tutor.getId())
                .setParameter("weekday", weekday)
                .setParameter("timeStart", timeStart)
                .setParameter("timeEnd", timeEnd)
                .setParameter("date", date)
                .getSingleResult();
        return count > 0;
    }

    @Override
    public int countPendingByTutorAndStudent(final Tutor tutor, final User student) {
        return em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r "
                + "WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId AND r.state = :pending", Long.class)
                .setParameter("tutorId", tutor.getId())
                .setParameter("studentId", student.getUserId())
                .setParameter("pending", ReservationState.PENDING)
                .getSingleResult()
                .intValue();
    }

    @Override
    public PageDTO<RecurringReservation> findByStudent(final User student,
                                                       final int page,
                                                       final int pageSize) {
        final long studentId = student.getUserId();
        final Long total = em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.student.userId = :studentId", Long.class)
                .setParameter("studentId", studentId)
                .getSingleResult();

        final List<Long> ids = em.createQuery(
                "SELECT r.recurringReservationId FROM RecurringReservation r WHERE r.student.userId = :studentId "
                + "ORDER BY r.weekday ASC, r.timeStart ASC, r.recurringReservationId DESC", Long.class)
                .setParameter("studentId", studentId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final Map<Long, RecurringReservation> byId = em.createQuery("""
                SELECT DISTINCT r FROM RecurringReservation r
                JOIN FETCH r.tutor t
                JOIN FETCH t.user
                LEFT JOIN FETCH t.languages
                WHERE r.recurringReservationId IN :ids
                """, RecurringReservation.class)
                .setParameter("ids", ids)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(RecurringReservation::getRecurringReservationId, Function.identity()));

        final List<RecurringReservation> items = ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public PageDTO<RecurringReservation> findByTutor(final User tutorUser,
                                                     final int page,
                                                     final int pageSize) {
        final long tutorId = tutorUser.getUserId();
        final Long total = em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutor.id = :tutorId", Long.class)
                .setParameter("tutorId", tutorId)
                .getSingleResult();

        final List<Long> ids = em.createQuery(
                "SELECT r.recurringReservationId FROM RecurringReservation r WHERE r.tutor.id = :tutorId "
                + "ORDER BY r.weekday ASC, r.timeStart ASC, r.recurringReservationId DESC", Long.class)
                .setParameter("tutorId", tutorId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (ids.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final Map<Long, RecurringReservation> byId = em.createQuery("""
                SELECT DISTINCT r FROM RecurringReservation r
                JOIN FETCH r.student s
                LEFT JOIN FETCH s.languages
                WHERE r.recurringReservationId IN :ids
                """, RecurringReservation.class)
                .setParameter("ids", ids)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(RecurringReservation::getRecurringReservationId, Function.identity()));

        final List<RecurringReservation> items = ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public int confirm(final RecurringReservation recurringReservation) {
        final int updated = em.createQuery(
                "UPDATE RecurringReservation r SET r.state = :confirmed "
                + "WHERE r.recurringReservationId = :recurringReservationId AND r.state = :pending")
                .setParameter("confirmed", ReservationState.CONFIRMED)
                .setParameter("pending", ReservationState.PENDING)
                .setParameter("recurringReservationId", recurringReservation.getRecurringReservationId())
                .executeUpdate();
        // A bulk UPDATE bypasses the persistence context: without a refresh
        // the managed instance keeps PENDING, and the next dirty flush of
        // it (e.g. a class info change) writes PENDING back over the row.
        if (updated == 1 && em.contains(recurringReservation)) {
            em.refresh(recurringReservation);
        }
        return updated;
    }

    @Override
    public void updateClassInfo(final RecurringReservation recurringReservation, final String classInfo) {
        Optional.ofNullable(em.find(RecurringReservation.class, recurringReservation.getRecurringReservationId()))
                .ifPresent(managed -> managed.updateClassInfo(classInfo));
    }

    @Override
    public void delete(final RecurringReservation recurringReservation) {
        em.createQuery("DELETE FROM RecurringReservation r WHERE r.recurringReservationId = :recurringReservationId")
                .setParameter("recurringReservationId", recurringReservation.getRecurringReservationId())
                .executeUpdate();
    }

    @Override
    public int deleteAllByTutor(final Tutor tutor) {
        return em.createQuery("DELETE FROM RecurringReservation r WHERE r.tutor.id = :tutorId")
                .setParameter("tutorId", tutor.getId())
                .executeUpdate();
    }
}
