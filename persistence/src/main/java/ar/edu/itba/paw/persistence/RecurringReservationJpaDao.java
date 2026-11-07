package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.List;
import java.util.function.Function;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;

import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.ReservationState;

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
    public List<RecurringReservation> findActiveByTutorId(final long tutorId) {
        return em.createQuery(
                "SELECT r FROM RecurringReservation r WHERE r.tutor.id = :tutorId AND r.state IN :states "
                + "ORDER BY r.weekday ASC, r.timeStart ASC", RecurringReservation.class)
                .setParameter("tutorId", tutorId)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .getResultList();
    }

    @Override
    public List<RecurringReservation> findActiveByTutorIdAndWeekday(final long tutorId, final short weekday) {
        return em.createQuery(
                "SELECT r FROM RecurringReservation r WHERE r.tutor.id = :tutorId AND r.weekday = :weekday "
                + "AND r.state IN :states ORDER BY r.timeStart ASC", RecurringReservation.class)
                .setParameter("tutorId", tutorId)
                .setParameter("weekday", weekday)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .getResultList();
    }

    @Override
    public List<RecurringReservation> findActiveByUser(final User user, final CalendarRole role,
                                                       final ReservationState state,
                                                       final LocalDate firstClassOnOrBefore) {
        final StringBuilder jpql = new StringBuilder(
                "SELECT r FROM RecurringReservation r "
                + "JOIN FETCH r.tutor t "
                + "JOIN FETCH t.user "
                + "JOIN FETCH r.student s "
                + "WHERE r.firstClassDate <= :firstClassOnOrBefore AND r.state IN :states");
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
        jpql.append(" ORDER BY r.weekday ASC, r.timeStart ASC, r.recurringReservationId ASC");

        final TypedQuery<RecurringReservation> query = em.createQuery(jpql.toString(), RecurringReservation.class)
                .setParameter("firstClassOnOrBefore", firstClassOnOrBefore)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .setParameter("userId", user.getUserId());
        if (state != null) {
            query.setParameter("state", state);
        }
        return query.getResultList();
    }

    @Override
    public List<RecurringReservation> findActiveByStudentId(final long studentId) {
        return em.createQuery(
                "SELECT r FROM RecurringReservation r WHERE r.student.userId = :studentId AND r.state IN :states "
                + "ORDER BY r.weekday ASC, r.timeStart ASC", RecurringReservation.class)
                .setParameter("studentId", studentId)
                .setParameter("states", Arrays.asList(ReservationState.PENDING, ReservationState.CONFIRMED))
                .getResultList();
    }

    @Override
    public PageDTO<RecurringReservation> findConfirmedInWeekday(short weekday, final int page, final int pageSize) {
        return findConfirmedInWeekday(weekday, null, page, pageSize);
    }

    @Override
    public PageDTO<RecurringReservation> findConfirmedInWeekday(short weekday, final LocalDate date, final int page, final int pageSize) {
        final String countSql = date != null
                ? """
                SELECT COUNT(*)
                FROM recurring_reservations
                WHERE state = 'CONFIRMED'
                  AND weekday = :weekday
                  AND first_class_date <= :date
                """
                : """
                SELECT COUNT(*)
                FROM recurring_reservations
                WHERE state = 'CONFIRMED'
                  AND weekday = :weekday
                """;

        final String idsSql = date != null
                ? """
                SELECT recurring_reservation_id
                FROM recurring_reservations
                WHERE state = 'CONFIRMED'
                  AND weekday = :weekday
                  AND first_class_date <= :date
                ORDER BY time_start ASC, recurring_reservation_id ASC
                """
                : """
                SELECT recurring_reservation_id
                FROM recurring_reservations
                WHERE state = 'CONFIRMED'
                  AND weekday = :weekday
                ORDER BY time_start ASC, recurring_reservation_id ASC
                """;

        final javax.persistence.Query countQuery = em.createNativeQuery(countSql).setParameter("weekday", weekday);
        final javax.persistence.Query idsQuery = em.createNativeQuery(idsSql).setParameter("weekday", weekday);
        if (date != null) {
            countQuery.setParameter("date", date);
            idsQuery.setParameter("date", date);
        }

        final Number total = (Number) countQuery.getSingleResult();

        @SuppressWarnings("unchecked")
        final List<Number> rawIds = idsQuery
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());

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

        final List<RecurringReservation> items = ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PageDTO<>(items, page, pageSize, total.intValue());
    }

    @Override
    public boolean hasOverlappingReservation(final long tutorId, final short weekday,
                                             final LocalTime timeStart, final LocalTime timeEnd) {
        final long count = (Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutor.id = :tutorId AND r.weekday = :weekday "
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
        final long count = (Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutor.id = :tutorId AND r.weekday = :weekday "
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
                + "WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId AND r.state = :pending")
                .setParameter("tutorId", tutorId)
                .setParameter("studentId", studentId)
                .setParameter("pending", ReservationState.PENDING)
                .getSingleResult()).intValue();
    }

	@Override
	public PageDTO<RecurringReservation> findByStudentId(final long studentId,
														final int page,
														final int pageSize) {
		final Number total = (Number) em.createNativeQuery("""
				SELECT COUNT(*)
				FROM recurring_reservations
				WHERE student_id = :studentId
				""")
			.setParameter("studentId", studentId)
			.getSingleResult();

		// 1: only the ids for this page (page is 1-based)
		@SuppressWarnings("unchecked")
		final List<Number> rawIds = em.createNativeQuery("""
				SELECT recurring_reservation_id
				FROM recurring_reservations
				WHERE student_id = :studentId
				ORDER BY weekday ASC, time_start ASC, recurring_reservation_id DESC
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
	public PageDTO<RecurringReservation> findByTutorId(final long tutorId,
													final int page,
													final int pageSize) {
		final Number total = (Number) em.createNativeQuery("""
				SELECT COUNT(*)
				FROM recurring_reservations
				WHERE tutor_id = :tutorId
				""")
			.setParameter("tutorId", tutorId)
			.getSingleResult();

		// 1: only the ids for this page (page is 1-based)
		@SuppressWarnings("unchecked")
		final List<Number> rawIds = em.createNativeQuery("""
				SELECT recurring_reservation_id
				FROM recurring_reservations
				WHERE tutor_id = :tutorId
				ORDER BY weekday ASC, time_start ASC, recurring_reservation_id DESC
				""")
			.setParameter("tutorId", tutorId)
			.setFirstResult((page - 1) * pageSize)
			.setMaxResults(pageSize)
			.getResultList();

		if (rawIds.isEmpty()) {
			return new PageDTO<>(List.of(), page, pageSize, total.intValue());
		}

		final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());

		// +1: load the entities with the student and the languages they study fetched, restore order via map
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
    public int countByStudentId(final long studentId) {
        return ((Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.student.userId = :studentId")
                .setParameter("studentId", studentId)
                .getSingleResult()).intValue();
    }

    @Override
    public int countByTutorId(final long tutorId) {
        return ((Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutor.id = :tutorId")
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
