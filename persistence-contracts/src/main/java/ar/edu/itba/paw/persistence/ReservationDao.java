package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;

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

    void cancel(long reservationId);

    void confirm(long reservationId);

    List<Reservation> findActiveByTutorId(long tutorId);

    /**
     * Takes a row lock on the tutor for the rest of the current transaction, so
     * that the overlap check and the insert that follow it run without another
     * booking for the same tutor slipping in between.
     */
    void lockForBooking(long tutorId);

    boolean hasOverlappingReservation(long tutorId, OffsetDateTime timeStart, OffsetDateTime timeEnd);
}
