package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.Objects;
import java.util.List;
import java.util.function.Function;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;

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
    public PageDTO<RecurringReservation> findActiveByTutor(final Tutor tutor, final int page, final int pageSize) {
        return findActive(tutor.getId(), CalendarRole.TUTOR, null, null, page, pageSize);
    }

    @Override
    public PageDTO<RecurringReservation> findActiveByUser(final User user, final CalendarRole role,
                                                          final ReservationState state,
                                                          final LocalDate firstClassOnOrBefore,
                                                          final int page, final int pageSize) {
        return findActive(user.getUserId(), role, state, firstClassOnOrBefore, page, pageSize);
    }

    private PageDTO<RecurringReservation> findActive(final long userId, final CalendarRole role,
                                                     final ReservationState state,
                                                     final LocalDate firstClassOnOrBefore,
                                                     final int page, final int pageSize) {
        final String where = activeByUserWhereClause(role, state, firstClassOnOrBefore);
        final Number total = (Number) bindActiveByUserParams(
                em.createNativeQuery("SELECT COUNT(*) FROM recurring_reservations " + where),
                userId, state, firstClassOnOrBefore)
                .getSingleResult();

        // 1: only the ids for this page (page is 1-based)
        @SuppressWarnings("unchecked")
        final List<Number> rawIds = bindActiveByUserParams(
                em.createNativeQuery("SELECT recurring_reservation_id FROM recurring_reservations " + where
                        + " ORDER BY weekday ASC, time_start ASC, recurring_reservation_id ASC"),
                userId, state, firstClassOnOrBefore)
                .setFirstResult((page - 1) * pageSize)
                .setMaxResults(pageSize)
                .getResultList();

        if (rawIds.isEmpty()) {
            return new PageDTO<>(List.of(), page, pageSize, total.intValue());
        }

        final List<Long> ids = rawIds.stream().map(Number::longValue).collect(Collectors.toList());
        return new PageDTO<>(loadWithPeopleByIds(ids), page, pageSize, total.intValue());
    }

    private static String activeByUserWhereClause(final CalendarRole role, final ReservationState state,
                                                  final LocalDate firstClassOnOrBefore) {
        final StringBuilder where = new StringBuilder();
        if (role == CalendarRole.TUTOR) {
            where.append("WHERE tutor_id = :userId");
        } else if (role == CalendarRole.STUDENT) {
            where.append("WHERE student_id = :userId");
        } else {
            where.append("WHERE (tutor_id = :userId OR student_id = :userId)");
        }
        if (firstClassOnOrBefore != null) {
            where.append(" AND first_class_date <= :firstClassOnOrBefore");
        }
        if (state != null) {
            where.append(" AND state = :state");
        }
        return where.toString();
    }

    private static Query bindActiveByUserParams(final Query query, final long userId,
                                                final ReservationState state,
                                                final LocalDate firstClassOnOrBefore) {
        query.setParameter("userId", userId);
        if (firstClassOnOrBefore != null) {
            query.setParameter("firstClassOnOrBefore", firstClassOnOrBefore);
        }
        if (state != null) {
            query.setParameter("state", state.name());
        }
        return query;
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

        final Query countQuery = em.createNativeQuery(countSql).setParameter("weekday", weekday);
        final Query idsQuery = em.createNativeQuery(idsSql).setParameter("weekday", weekday);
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
        final long count = (Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutor.id = :tutorId AND r.weekday = :weekday "
                + "AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart")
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
        final long count = (Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r WHERE r.tutor.id = :tutorId AND r.weekday = :weekday "
                + "AND r.timeStart < :timeEnd AND r.timeEnd > :timeStart "
                + "AND r.firstClassDate <= :date")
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
        return ((Long) em.createQuery(
                "SELECT COUNT(r) FROM RecurringReservation r "
                + "WHERE r.tutor.id = :tutorId AND r.student.userId = :studentId AND r.state = :pending")
                .setParameter("tutorId", tutor.getId())
                .setParameter("studentId", student.getUserId())
                .setParameter("pending", ReservationState.PENDING)
                .getSingleResult()).intValue();
    }

	@Override
	public PageDTO<RecurringReservation> findByStudent(final User student,
														final int page,
														final int pageSize) {
		final long studentId = student.getUserId();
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
	public PageDTO<RecurringReservation> findByTutor(final User tutorUser,
													final int page,
													final int pageSize) {
		final long tutorId = tutorUser.getUserId();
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
}
