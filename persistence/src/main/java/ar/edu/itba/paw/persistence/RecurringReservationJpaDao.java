package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.RecurringReservationWithCounterpart;
import ar.edu.itba.paw.model.ReservationState;

@Repository
public class RecurringReservationJpaDao implements RecurringReservationDao {

    @PersistenceContext
    private EntityManager em;

    @Override
    public RecurringReservation create(
            final long tutorId,
            final long studentId,
            final Language language,
            final short weekday,
            final LocalTime timeStart,
            final LocalTime timeEnd,
            final LocalDate firstClassDate,
            final BigDecimal price,
            final String currency
    ) {
        final RecurringReservation recurringReservation = new RecurringReservation(
                tutorId, studentId, language, weekday, timeStart, timeEnd, firstClassDate, price, currency);
        em.persist(recurringReservation);
        return recurringReservation;
    }

    @Override
    public Optional<RecurringReservation> findById(final long recurringReservationId) {
        return Optional.ofNullable(em.find(RecurringReservation.class, recurringReservationId));
    }

    @Override
    public List<RecurringReservation> findActiveByTutorId(final long tutorId) {
        return em.createQuery(
                "SELECT r FROM RecurringReservation r WHERE r.tutorId = :tutorId AND r.state IN :states "
                + "ORDER BY r.weekday ASC, r.timeStart ASC", RecurringReservation.class)
                .setParameter("tutorId", tutorId)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .getResultList();
    }

    @Override
    public List<RecurringReservation> findActiveByTutorIdAndWeekday(final long tutorId, final short weekday) {
        return em.createQuery(
                "SELECT r FROM RecurringReservation r WHERE r.tutorId = :tutorId AND r.weekday = :weekday "
                + "AND r.state IN :states ORDER BY r.timeStart ASC", RecurringReservation.class)
                .setParameter("tutorId", tutorId)
                .setParameter("weekday", weekday)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .getResultList();
    }

    @Override
    public List<RecurringReservation> findActiveByStudentId(final long studentId) {
        return em.createQuery(
                "SELECT r FROM RecurringReservation r WHERE r.studentId = :studentId AND r.state IN :states "
                + "ORDER BY r.weekday ASC, r.timeStart ASC", RecurringReservation.class)
                .setParameter("studentId", studentId)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .getResultList();
    }

    @Override
    public boolean hasOverlappingReservation(final long tutorId, final short weekday,
                                             final LocalTime timeStart, final LocalTime timeEnd) {
        final Long count = (Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutorId = :tutorId AND r.weekday = :weekday "
                + "AND r.state <> :cancelled AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart")
                .setParameter("tutorId", tutorId)
                .setParameter("weekday", weekday)
                .setParameter("cancelled", ReservationState.CANCELLED)
                .setParameter("timeStart", timeStart)
                .setParameter("timeEnd", timeEnd)
                .getSingleResult();
        return count > 0;
    }

    @Override
    public boolean hasOverlappingReservationOnDate(final long tutorId, final LocalDate date, final short weekday,
                                                   final LocalTime timeStart, final LocalTime timeEnd) {
        final Long count = (Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutorId = :tutorId AND r.weekday = :weekday "
                + "AND r.state <> :cancelled AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart "
                + "AND r.firstClassDate <= :date")
                .setParameter("tutorId", tutorId)
                .setParameter("weekday", weekday)
                .setParameter("cancelled", ReservationState.CANCELLED)
                .setParameter("timeStart", timeStart)
                .setParameter("timeEnd", timeEnd)
                .setParameter("date", date)
                .getSingleResult();
        return count > 0;
    }

    @Override
    public int countPendingByTutorAndStudent(final long tutorId, final long studentId) {
        return ((Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r "
                + "WHERE r.tutorId = :tutorId AND r.studentId = :studentId AND r.state = :pending")
                .setParameter("tutorId", tutorId)
                .setParameter("studentId", studentId)
                .setParameter("pending", ReservationState.PENDING)
                .getSingleResult()).intValue();
    }

    @Override
    public List<RecurringReservationWithCounterpart> findByStudentIdWithTutorName(final long studentId,
                                                                                  final int page,
                                                                                  final int pageSize) {
        final List<Object[]> rows = em.createQuery(
                "SELECT r, t.name, t.email FROM RecurringReservation r, User t "
                + "WHERE t.userId = r.tutorId AND r.studentId = :studentId "
                + "ORDER BY r.weekday ASC, r.timeStart ASC, r.recurringReservationId DESC", Object[].class)
                .setParameter("studentId", studentId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        return rows.stream()
                .map(row -> new RecurringReservationWithCounterpart(
                        (RecurringReservation) row[0],
                        (String) row[1],
                        (String) row[2]))
                .collect(Collectors.toList());
    }

    @Override
    public List<RecurringReservationWithCounterpart> findByTutorIdWithStudentName(final long tutorId,
                                                                                  final int page,
                                                                                  final int pageSize) {
        final List<Object[]> rows = em.createQuery(
                "SELECT r, s.name, s.email FROM RecurringReservation r, User s "
                + "WHERE s.userId = r.studentId AND r.tutorId = :tutorId "
                + "ORDER BY r.weekday ASC, r.timeStart ASC, r.recurringReservationId DESC", Object[].class)
                .setParameter("tutorId", tutorId)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        return rows.stream()
                .map(row -> new RecurringReservationWithCounterpart(
                        (RecurringReservation) row[0],
                        (String) row[1],
                        (String) row[2]))
                .collect(Collectors.toList());
    }

    @Override
    public int countByStudentId(final long studentId) {
        return ((Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.studentId = :studentId")
                .setParameter("studentId", studentId)
                .getSingleResult()).intValue();
    }

    @Override
    public int countByTutorId(final long tutorId) {
        return ((Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutorId = :tutorId")
                .setParameter("tutorId", tutorId)
                .getSingleResult()).intValue();
    }

    @Override
    public int confirm(final long recurringReservationId) {
        return em.createQuery(
                "UPDATE RecurringReservation r SET r.state = :confirmed "
                + "WHERE r.recurringReservationId = :recurringReservationId AND r.state = :pending")
                .setParameter("confirmed", ReservationState.CONFIRMED)
                .setParameter("pending", ReservationState.PENDING)
                .setParameter("recurringReservationId", recurringReservationId)
                .executeUpdate();
    }

    @Override
    public void delete(final long recurringReservationId) {
        em.createQuery("DELETE FROM RecurringReservation r WHERE r.recurringReservationId = :recurringReservationId")
                .setParameter("recurringReservationId", recurringReservationId)
                .executeUpdate();
    }
}
