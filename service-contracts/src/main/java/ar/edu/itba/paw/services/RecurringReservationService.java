package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.WeeklyGrid;

public interface RecurringReservationService {

    String NOTIFICATION_SCHEDULE = "0 0 12 * * ?";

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
     * Calculates the first upcoming date when the recurring class can actually take place.
     * If the upcoming occurrence of that weekday is occupied by a single reservation,
     * it defers to the next free occurrence of that weekday (the following week).
     */
    LocalDate calculateNextFreeClassDate(long tutorId, short weekday, LocalTime timeStart, LocalTime timeEnd, ZoneId zone);

    PageDTO<RecurringReservation> getByStudentId(long studentId, int page, int pageSize);

    PageDTO<RecurringReservation> getByTutorId(long tutorId, int page, int pageSize);

    RecurringReservation confirmReservation(long recurringReservationId);

    RecurringReservation cancelByStudent(long recurringReservationId);

    RecurringReservation cancelByTutor(long recurringReservationId);

    int notifyNextDayReservations();
}
