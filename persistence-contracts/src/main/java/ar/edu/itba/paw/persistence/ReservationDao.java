package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationWithCounterpart;

public interface ReservationDao {

    Reservation create(
            long tutorId,
            long studentId,
            Language language,
            Long availabilityId,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd,
            BigDecimal price,
            String currency);

    Optional<Reservation> findById(long reservationId);

    List<Reservation> findByTutorId(long tutorId);

    List<Reservation> findByStudentId(long studentId);

    /** The student's "my classes" tab: joins the tutor's name in one query, no N+1. */
    List<ReservationWithCounterpart> findByStudentIdWithTutorName(long studentId, final int pageSize, final int pageNumber);

    /** The tutor's "my classes" tab: joins the student's name in one query, no N+1. */
    List<ReservationWithCounterpart> findByTutorIdWithStudentName(long tutorId, final int pageSize, final int pageNumber);

    /** Cancelling a reservation deletes it: a cancelled class is not kept around. */
    void delete(long reservationId);

    void confirm(long reservationId);

    /**
     * The pending or confirmed reservations of a tutor that touch the
     * {@code [from, to)} window: what the booking grid paints as taken for the
     * days it shows.
     */
    List<Reservation> findActiveByTutorIdBetween(long tutorId, OffsetDateTime from, OffsetDateTime to);

    /**
     * Takes a row lock on the tutor for the rest of the current transaction, so
     * that the overlap check and the insert that follow it run without another
     * booking for the same tutor slipping in between.
     */
    void lockForBooking(long tutorId);

    boolean hasOverlappingReservation(long tutorId, OffsetDateTime timeStart, OffsetDateTime timeEnd);
}
