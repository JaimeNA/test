package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.WeeklyGrid;

public interface RecurringReservationService {

    /**
     * Books a weekly recurring class for a student with a tutor.
     * Evaluates availability against the tutor's weekly recurring calendar.
     */
    RecurringReservation bookRecurringClass(
            long tutorId,
            long studentId,
            Language language,
            OffsetDateTime timeStart,
            OffsetDateTime timeEnd
    );

    RecurringReservation getById(long recurringReservationId);

    /** The active recurring reservations of a tutor projected onto the seven days starting on firstDay. */
    WeeklyGrid getRecurringBookedGrid(long tutorId, ZoneId zone, LocalDate firstDay);

    /** The active recurring reservations of a tutor projected onto the seven days starting on firstDay, on or after their first class date. */
    WeeklyGrid getEffectiveRecurringBookedGrid(long tutorId, ZoneId zone, LocalDate firstDay);

    /** Whether an active recurring reservation overlaps with the slot. */
    boolean hasOverlappingRecurringReservation(long tutorId, short weekday, LocalTime timeStart, LocalTime timeEnd);

    /** Whether an active recurring reservation overlaps with the slot on or after its first class date. */
    boolean hasOverlappingRecurringReservationOnDate(long tutorId, LocalDate date, short weekday, LocalTime timeStart, LocalTime timeEnd);

    /**
     * Calculates the first upcoming date when the recurring class can take place,
     * which is the first occurrence of that weekday on or after the tutor's minimum advance notice.
     */
    LocalDate calculateFirstClassDate(short weekday, int minAdvanceDays, ZoneId zone);

    /**
     * Finds active single reservations that conflict with this recurring reservation
     * on or after its first class date.
     */
    List<Reservation> getConflictingSingleReservations(long recurringReservationId);

    /**
     * Finds active single reservations that conflict with any of the tutor's pending recurring reservations,
     * keyed by recurringReservationId. Recurring reservations without conflicts are omitted from the map.
     */
    Map<Long, List<Reservation>> getPendingConflictsForTutor(long tutorId);

    /**
     * The PENDING or CONFIRMED recurring reservations of the user whose first class is on or before the given date.
     * A null role means either side; a non-null state narrows further.
     */
    List<RecurringReservation> findActiveByUser(User user, CalendarRole role, ReservationState state,
                                                LocalDate firstClassOnOrBefore);

    PageDTO<RecurringReservation> getByStudentId(long studentId, int page, int pageSize);

    PageDTO<RecurringReservation> getByTutorId(long tutorId, int page, int pageSize);

    RecurringReservation confirmReservation(long recurringReservationId);

    RecurringReservation cancelByStudent(long recurringReservationId);

    RecurringReservation cancelByTutor(long recurringReservationId);

    int notifyNextDayReservations();
}
