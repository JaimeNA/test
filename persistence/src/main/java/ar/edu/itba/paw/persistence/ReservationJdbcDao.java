package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.ReservationWithCounterpart;

@Repository
public class ReservationJdbcDao implements ReservationDao {

    private static final String TABLE = "reservations";
    private static final String ID_COLUMN = "reservation_id";

    private static final String SELECT_BY_ID =
            "SELECT reservation_id, tutor_id, student_id, language_code, availability_id, "
            + "time_start, time_end, state, price, currency, created_at, cancelled_at "
            + "FROM reservations WHERE reservation_id = :reservationId";

    private static final String SELECT_BY_TUTOR_ID =
            "SELECT reservation_id, tutor_id, student_id, language_code, availability_id, "
            + "time_start, time_end, state, price, currency, created_at, cancelled_at "
            + "FROM reservations WHERE tutor_id = :tutorId ORDER BY time_start DESC";

    private static final String SELECT_BY_STUDENT_ID =
            "SELECT reservation_id, tutor_id, student_id, language_code, availability_id, "
            + "time_start, time_end, state, price, currency, created_at, cancelled_at "
            + "FROM reservations WHERE student_id = :studentId ORDER BY time_start DESC";

    // "r." prefix on every reservation column: both queries below join
    // "users" under a second alias, so the reservation columns need to be
    // disambiguated from that second table too.
    private static final String SELECT_BY_STUDENT_ID_WITH_TUTOR_NAME_IDS =
			"SELECT r.reservation_id "
			+ "FROM reservations r "
			+ "WHERE r.student_id = :studentId ORDER BY r.time_start DESC"
			+ " LIMIT :limit OFFSET :offset";

    private static final String SELECT_BY_RESERVATION_ID_WITH_TUTOR_NAME =
            "SELECT r.reservation_id, r.tutor_id, r.student_id, r.language_code, r.availability_id, "
            + "r.time_start, r.time_end, r.state, r.price, r.currency, r.created_at, r.cancelled_at, "
            + "t.name AS counterpart_name, t.email AS counterpart_email "
            + "FROM reservations r JOIN users t ON t.user_id = r.tutor_id "
            + "WHERE r.reservation_id IN (:reservationIds)";

    private static final String SELECT_BY_TUTOR_ID_WITH_TUTOR_NAME_IDS =
			"SELECT r.reservation_id "
			+ "FROM reservations r "
			+ "WHERE r.tutor_id = :tutorId ORDER BY r.time_start DESC"
			+ " LIMIT :limit OFFSET :offset";

    private static final String SELECT_BY_RESERVATION_ID_WITH_STUDENT_NAME =
            "SELECT r.reservation_id, r.tutor_id, r.student_id, r.language_code, r.availability_id, "
            + "r.time_start, r.time_end, r.state, r.price, r.currency, r.created_at, r.cancelled_at, "
            + "s.name AS counterpart_name, s.email AS counterpart_email "
            + "FROM reservations r JOIN users s ON s.user_id = r.student_id "
            + "WHERE r.reservation_id IN (:reservationIds)";

    private static final String SELECT_ACTIVE_BY_TUTOR_ID_BETWEEN =
            "SELECT reservation_id, tutor_id, student_id, language_code, availability_id, "
            + "time_start, time_end, state, price, currency, created_at, cancelled_at "
            + "FROM reservations WHERE tutor_id = :tutorId AND state IN ('PENDING', 'CONFIRMED') "
            + "AND time_start < :to AND time_end > :from ORDER BY time_start ASC";

    private static final String COUNT_OVERLAPPING =
            "SELECT COUNT(*) FROM reservations "
            + "WHERE tutor_id = :tutorId AND state <> 'CANCELLED' "
            + "AND time_start < :timeEnd AND time_end > :timeStart";

    private static final String COUNT_BY_STUDENT_ID =
            "SELECT COUNT(*) FROM reservations WHERE student_id = :studentId";

    private static final String COUNT_BY_TUTOR_ID =
            "SELECT COUNT(*) FROM reservations WHERE tutor_id = :tutorId";

    private static final String COUNT_PENDING_BY_TUTOR_AND_STUDENT =
            "SELECT COUNT(*) FROM reservations "
            + "WHERE tutor_id = :tutorId AND student_id = :studentId AND state = 'PENDING'";

    private static final String DELETE_STALE_PENDING =
            "DELETE FROM reservations WHERE state = 'PENDING' AND created_at < :cutoff";

    private static final String LOCK_TUTOR_FOR_BOOKING =
            "SELECT tutor_id FROM tutor_profiles WHERE tutor_id = :tutorId FOR UPDATE";

    private static final String UPDATE_CONFIRM =
            "UPDATE reservations SET state = :state WHERE reservation_id = :reservationId AND state = 'PENDING'";

    private static final String INSERT_CLASS_RECORD =
            "INSERT INTO class_records (reservation_id, tutor_id, student_id, time_end) "
            + "VALUES (:reservationId, :tutorId, :studentId, :timeEnd)";

    private static final String DELETE_CLASS_RECORD_IF_UPCOMING =
            "DELETE FROM class_records WHERE reservation_id = :reservationId AND time_end > :now";

    private static final String COUNT_COMPLETED_CLASS =
            "SELECT COUNT(*) FROM class_records WHERE student_id = :studentId AND tutor_id = :tutorId AND time_end <= :now";

    private static final RowMapper<Reservation> ROW_MAPPER = (rs, rowNum) -> {
        final long reservationId = rs.getLong("reservation_id");
        final long tutorId = rs.getLong("tutor_id");
        final long studentId = rs.getLong("student_id");
        final Language language = Language.fromCode(rs.getString("language_code"));
        final Long availabilityId = rs.getObject("availability_id") != null ? rs.getLong("availability_id") : null;
        
        final Timestamp startTs = rs.getTimestamp("time_start");
        final OffsetDateTime timeStart = startTs != null ? startTs.toInstant().atOffset(ZoneOffset.UTC) : null;

        final Timestamp endTs = rs.getTimestamp("time_end");
        final OffsetDateTime timeEnd = endTs != null ? endTs.toInstant().atOffset(ZoneOffset.UTC) : null;

        final ReservationState state = ReservationState.valueOf(rs.getString("state"));
        final BigDecimal price = rs.getBigDecimal("price");
        final String currency = rs.getString("currency");

        final Timestamp createdTs = rs.getTimestamp("created_at");
        final OffsetDateTime createdAt = createdTs != null ? createdTs.toInstant().atOffset(ZoneOffset.UTC) : null;

        final Timestamp cancelledTs = rs.getTimestamp("cancelled_at");
        final OffsetDateTime cancelledAt = cancelledTs != null ? cancelledTs.toInstant().atOffset(ZoneOffset.UTC) : null;

        return new Reservation(
                reservationId, tutorId, studentId, language, availabilityId,
                timeStart, timeEnd, state, price, currency, createdAt, cancelledAt
        );
    };

    private static final RowMapper<ReservationWithCounterpart> WITH_COUNTERPART_ROW_MAPPER = (rs, rowNum) ->
            new ReservationWithCounterpart(ROW_MAPPER.mapRow(rs, rowNum), rs.getString("counterpart_name"),
                    rs.getString("counterpart_email"));

    private final SimpleJdbcInsert insert;
    private final NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    public ReservationJdbcDao(final DataSource dataSource) {
        this.insert = new SimpleJdbcInsert(dataSource)
                .withTableName(TABLE)
                .usingGeneratedKeyColumns(ID_COLUMN);
        this.jdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public Reservation create(
            final long tutorId,
            final long studentId,
            final Language language,
            final Long availabilityId,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd,
            final BigDecimal price,
            final String currency
    ) {
        final OffsetDateTime createdAt = OffsetDateTime.now();
        final ReservationState state = ReservationState.PENDING;

        final Map<String, Object> values = new HashMap<>();
        values.put("tutor_id", tutorId);
        values.put("student_id", studentId);
        values.put("language_code", language.getCode());
        values.put("availability_id", availabilityId);
        values.put("time_start", Timestamp.from(timeStart.toInstant()));
        values.put("time_end", Timestamp.from(timeEnd.toInstant()));
        values.put("state", state.name());
        values.put("price", price);
        values.put("currency", currency);
        values.put("created_at", Timestamp.from(createdAt.toInstant()));
        values.put("cancelled_at", null);

        final long reservationId = insert.executeAndReturnKey(values).longValue();

        return new Reservation(
                reservationId, tutorId, studentId, language, availabilityId,
                timeStart, timeEnd, state, price, currency, createdAt, null
        );
    }

    @Override
    public Optional<Reservation> findById(final long reservationId) {
        return jdbcTemplate.query(SELECT_BY_ID, new MapSqlParameterSource("reservationId", reservationId), ROW_MAPPER)
                .stream()
                .findFirst();
    }

    @Override
    public List<Reservation> findByTutorId(final long tutorId) {
        return jdbcTemplate.query(SELECT_BY_TUTOR_ID, new MapSqlParameterSource("tutorId", tutorId), ROW_MAPPER);
    }

    @Override
    public List<Reservation> findByStudentId(final long studentId) {
        return jdbcTemplate.query(SELECT_BY_STUDENT_ID, new MapSqlParameterSource("studentId", studentId), ROW_MAPPER);
    }

    @Override
    public List<ReservationWithCounterpart> findByStudentIdWithTutorName(final long studentId, final int page, final int pageSize) {

        List<Long> reservationIds = jdbcTemplate.query(SELECT_BY_STUDENT_ID_WITH_TUTOR_NAME_IDS,
                new MapSqlParameterSource()
					.addValue("studentId", studentId)
					.addValue("limit", pageSize)
					.addValue("offset", (long) (page - 1) * pageSize),
				(rs, rowNum) -> rs.getLong("reservation_id"));

        if (reservationIds.isEmpty()) {
            return Collections.emptyList();
        }

        // Second query, get the actual objects
        final List<ReservationWithCounterpart> reservations = jdbcTemplate.query(
                SELECT_BY_RESERVATION_ID_WITH_TUTOR_NAME, 
				new MapSqlParameterSource("reservationIds", reservationIds), WITH_COUNTERPART_ROW_MAPPER);
 
        final Map<Long, ReservationWithCounterpart> reservationWithCounterpartById = reservations.stream()
                .collect(Collectors.toMap(r -> r.getReservation().getReservationId(), reservation -> reservation));
 
        return reservationIds.stream()
                .map(reservationWithCounterpartById::get)
                .collect(Collectors.toList());
    }

    @Override
    public List<ReservationWithCounterpart> findByTutorIdWithStudentName(final long tutorId, final int page, final int pageSize) {

        List<Long> reservationIds = jdbcTemplate.query(SELECT_BY_TUTOR_ID_WITH_TUTOR_NAME_IDS,
                new MapSqlParameterSource()
					.addValue("tutorId", tutorId)
					.addValue("limit", pageSize)
					.addValue("offset", (long) (page - 1) * pageSize),
				(rs, rowNum) -> rs.getLong("reservation_id"));

        if (reservationIds.isEmpty()) {
            return Collections.emptyList();
        }

        // Second query, get the actual objects
        final List<ReservationWithCounterpart> reservations = jdbcTemplate.query(
                SELECT_BY_RESERVATION_ID_WITH_STUDENT_NAME, 
				new MapSqlParameterSource("reservationIds", reservationIds), WITH_COUNTERPART_ROW_MAPPER);
 
        final Map<Long, ReservationWithCounterpart> reservationWithCounterpartById = reservations.stream()
                .collect(Collectors.toMap(r -> r.getReservation().getReservationId(), reservation -> reservation));
 
        return reservationIds.stream()
                .map(reservationWithCounterpartById::get)
                .collect(Collectors.toList());
    }

    @Override
    public int countByStudentId(final long studentId) {
        return jdbcTemplate.queryForObject(
                COUNT_BY_STUDENT_ID, new MapSqlParameterSource("studentId", studentId), Integer.class);
    }

    @Override
    public int countByTutorId(final long tutorId) {
        return jdbcTemplate.queryForObject(
                COUNT_BY_TUTOR_ID, new MapSqlParameterSource("tutorId", tutorId), Integer.class);
    }

    @Override
    public int countPendingByTutorAndStudent(final long tutorId, final long studentId) {
        return jdbcTemplate.queryForObject(
                COUNT_PENDING_BY_TUTOR_AND_STUDENT,
                new MapSqlParameterSource().addValue("tutorId", tutorId).addValue("studentId", studentId),
                Integer.class);
    }

    @Override
    public int expireStalePendingReservations(final OffsetDateTime cutoff) {
        return jdbcTemplate.update(DELETE_STALE_PENDING,
                new MapSqlParameterSource().addValue("cutoff", Timestamp.from(cutoff.toInstant())));
    }

    @Override
    public void lockForBooking(final long tutorId) {
        // queryForList: no row for an unknown tutor is fine (the service still
        // throws TutorNotFoundException from its own lookup). FOR UPDATE holds
        // the row lock until the surrounding @Transactional commits, so two
        // bookings for the same tutor cannot run their overlap check and insert
        // at the same time.
        jdbcTemplate.queryForList(LOCK_TUTOR_FOR_BOOKING, new MapSqlParameterSource("tutorId", tutorId));
    }

    @Override
    public void delete(final long reservationId) {
        final String sql = "DELETE FROM reservations WHERE reservation_id = :reservationId";
        jdbcTemplate.update(sql, new MapSqlParameterSource("reservationId", reservationId));
    }

    @Override
    public int confirm(final long reservationId) {
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("reservationId", reservationId)
                .addValue("state", ReservationState.CONFIRMED.name());
        return jdbcTemplate.update(UPDATE_CONFIRM, params);
    }

    @Override
    public List<Reservation> findActiveByTutorIdBetween(final long tutorId, final OffsetDateTime from,
                                                         final OffsetDateTime to) {
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("tutorId", tutorId)
                .addValue("from", Timestamp.from(from.toInstant()))
                .addValue("to", Timestamp.from(to.toInstant()));
        return jdbcTemplate.query(SELECT_ACTIVE_BY_TUTOR_ID_BETWEEN, params, ROW_MAPPER);
    }

    @Override
    public boolean hasOverlappingReservation(final long tutorId, final OffsetDateTime timeStart, final OffsetDateTime timeEnd) {
        final MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("tutorId", tutorId)
                .addValue("timeStart", Timestamp.from(timeStart.toInstant()))
                .addValue("timeEnd", Timestamp.from(timeEnd.toInstant()));

        final Integer count = jdbcTemplate.queryForObject(COUNT_OVERLAPPING, params, Integer.class);
        return count != null && count > 0;
    }

    @Override
    public void recordClass(final long reservationId, final long tutorId, final long studentId,
                            final OffsetDateTime timeEnd) {
        jdbcTemplate.update(INSERT_CLASS_RECORD, new MapSqlParameterSource()
                .addValue("reservationId", reservationId)
                .addValue("tutorId", tutorId)
                .addValue("studentId", studentId)
                .addValue("timeEnd", Timestamp.from(timeEnd.toInstant())));
    }

    @Override
    public void deleteClassRecordIfUpcoming(final long reservationId, final OffsetDateTime now) {
        jdbcTemplate.update(DELETE_CLASS_RECORD_IF_UPCOMING, new MapSqlParameterSource()
                .addValue("reservationId", reservationId)
                .addValue("now", Timestamp.from(now.toInstant())));
    }

    @Override
    public boolean hasCompletedClass(final long studentId, final long tutorId, final OffsetDateTime now) {
        final Integer count = jdbcTemplate.queryForObject(COUNT_COMPLETED_CLASS, new MapSqlParameterSource()
                .addValue("studentId", studentId)
                .addValue("tutorId", tutorId)
                .addValue("now", Timestamp.from(now.toInstant())), Integer.class);
        return count != null && count > 0;
    }
}


