package ar.edu.itba.paw.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.RecurringReservation;

public interface RecurringReservationDao {

    RecurringReservation create(
            Tutor tutor,
            User student,
            Language language,
            short weekday,
            LocalTime timeStart,
            LocalTime timeEnd,
            LocalDate firstClassDate,
            BigDecimal price,
            String currency
    );

    Optional<RecurringReservation> findById(long recurringReservationId);

    /** All pending or confirmed recurring reservations for a tutor. */
    List<RecurringReservation> findActiveByTutorId(long tutorId);

    /** All pending or confirmed recurring reservations for a tutor on a given weekday. */
    List<RecurringReservation> findActiveByTutorIdAndWeekday(long tutorId, short weekday);

    /**
     * The PENDING/CONFIRMED recurring reservations of a user whose first class is on or before the given date.
     * A null role means either side; a non-null state narrows further. Tutor, tutor user and student are fetched.
     */
    List<RecurringReservation> findActiveByUser(User user, CalendarRole role, ReservationState state,
                                                LocalDate firstClassOnOrBefore);

    /** All pending or confirmed recurring reservations for a student. */
    List<RecurringReservation> findActiveByStudentId(long studentId);

    /**
     * The confirmed reservations of a user that is scheduled for the weekday on or before the given date.
     */
    PageDTO<RecurringReservation> findConfirmedInWeekday(short weekday, LocalDate date, final int page, final int pageSize);

    /**
     * The confirmed reservations of a user that is scheduled for the weekday.
     */
    PageDTO<RecurringReservation> findConfirmedInWeekday(short weekday, final int page, final int pageSize);

    /** True if an active (PENDING or CONFIRMED) recurring reservation overlaps with the slot. */
    boolean hasOverlappingReservation(long tutorId, short weekday, LocalTime timeStart, LocalTime timeEnd);

    /** True if an active (PENDING or CONFIRMED) recurring reservation overlaps with the slot on or after its first class date. */
    boolean hasOverlappingReservationOnDate(long tutorId, LocalDate date, short weekday, LocalTime timeStart, LocalTime timeEnd);

    /** How many PENDING recurring requests this student has open against this tutor. */
    int countPendingByTutorAndStudent(long tutorId, long studentId);

    /** Paged recurring classes for the student tab, joined with tutor name and email. */
    PageDTO<RecurringReservation> findByStudentId(long studentId, int page, int pageSize);

    /** Paged recurring classes for the tutor tab, joined with student name and email. */
    PageDTO<RecurringReservation> findByTutorId(long tutorId, int page, int pageSize);

    /** Total count of recurring reservations for a student. */
    int countByStudentId(long studentId);

    /** Total count of recurring reservations for a tutor. */
    int countByTutorId(long tutorId);

    /**
     * Confirms a PENDING recurring reservation.
     * @return how many rows were updated: 0 or 1.
     */
    int confirm(long recurringReservationId);

    /** Deletes a recurring reservation. */
    void delete(long recurringReservationId);
}
