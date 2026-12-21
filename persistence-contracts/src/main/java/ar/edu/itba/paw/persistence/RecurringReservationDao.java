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
import ar.edu.itba.paw.model.dto.RecurringReservationSearchCriteriaDTO;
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

    /**
     * A page of the weekly classes matching {@code criteria}, the latest first class first (by date,
     * then time, then id, all newest first), with tutor, tutor's user and student loaded. The total
     * counts with the same filters.
     */
    PageDTO<RecurringReservation> search(RecurringReservationSearchCriteriaDTO criteria, int page, int pageSize);

    /** A page of the PENDING or CONFIRMED recurring reservations for a tutor, ordered by weekday, start time and id. */
    PageDTO<RecurringReservation> findActiveByTutor(Tutor tutor, int page, int pageSize);

    /** All PENDING or CONFIRMED recurring reservations for a tutor, ordered by weekday, start time and id. */
    List<RecurringReservation> findActiveByTutor(Tutor tutor);

    /**
     * A page of the PENDING/CONFIRMED recurring reservations of a user whose first class is on or before the given date.
     * A null role means either side; a non-null state narrows further; a null date means no bound on the first class.
     * Tutor, tutor user and student are fetched.
     */
    PageDTO<RecurringReservation> findActiveByUser(User user, CalendarRole role, ReservationState state,
                                                   LocalDate firstClassOnOrBefore, int page, int pageSize);

    /**
     * All PENDING/CONFIRMED recurring reservations of a user whose first class is on or before the given date,
     * ordered by weekday, start time and id, with tutor, tutor user and student fetched.
     */
    List<RecurringReservation> findActiveByUser(User user, CalendarRole role, ReservationState state,
                                                LocalDate firstClassOnOrBefore);

    /**
     * The confirmed reservations of a user that is scheduled for the weekday on or before the given date.
     */
    PageDTO<RecurringReservation> findConfirmedInWeekday(short weekday, LocalDate date, final int page, final int pageSize);

    /**
     * The confirmed reservations of a user that is scheduled for the weekday.
     */
    PageDTO<RecurringReservation> findConfirmedInWeekday(short weekday, final int page, final int pageSize);

    /** True if an active (PENDING or CONFIRMED) recurring reservation overlaps with the slot. */
    boolean hasOverlappingReservation(Tutor tutor, short weekday, LocalTime timeStart, LocalTime timeEnd);

    /** True if an active (PENDING or CONFIRMED) recurring reservation overlaps with the slot on or after its first class date. */
    boolean hasOverlappingReservationOnDate(Tutor tutor, LocalDate date, short weekday, LocalTime timeStart, LocalTime timeEnd);

    /** How many PENDING recurring requests this student has open against this tutor. */
    int countPendingByTutorAndStudent(Tutor tutor, User student);

    /** Paged recurring classes for the student tab, joined with tutor name and email. */
    PageDTO<RecurringReservation> findByStudent(User student, int page, int pageSize);

    /** Paged recurring classes for the tutor tab; the tutor's id is its user's id, so a non-tutor has none. */
    PageDTO<RecurringReservation> findByTutor(User tutorUser, int page, int pageSize);

    /**
     * Confirms a PENDING recurring reservation.
     * @return how many rows were updated: 0 or 1.
     */
    int confirm(RecurringReservation recurringReservation);

    /**
     * Updates the tutor-editable class information (address or meeting link)
     * of a recurring reservation.
     */
    void updateClassInfo(RecurringReservation recurringReservation, String classInfo);

    /** Deletes a recurring reservation. */
    void delete(RecurringReservation recurringReservation);

    /** Deletes every recurring reservation of the tutor in one statement; returns how many. */
    int deleteAllByTutor(Tutor tutor);
}
