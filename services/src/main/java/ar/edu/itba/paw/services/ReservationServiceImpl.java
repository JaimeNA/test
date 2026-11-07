package ar.edu.itba.paw.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.WeeklyTimeRange;
import ar.edu.itba.paw.model.dto.BookingCalendarDTO;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyGrid;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationInThePastException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideBookingWindowException;
import ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.persistence.ReservationDao;

@Service
public class ReservationServiceImpl implements ReservationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReservationServiceImpl.class);

    private final ReservationDao reservationDao;
    private final UserService userService;
    private final TutorService tutorService;
    private final EmailService emailService;
    private final NotificationService notificationService;
    private final RecurringReservationService recurringReservationService;

    @Autowired
    public ReservationServiceImpl(
            final ReservationDao reservationDao,
            final UserService userService,
            final TutorService tutorService,
            final EmailService emailService,
            final NotificationService notificationService,
            @Lazy final RecurringReservationService recurringReservationService
    ) {
        this.reservationDao = reservationDao;
        this.userService = userService;
        this.tutorService = tutorService;
        this.emailService = emailService;
        this.notificationService = notificationService;
        this.recurringReservationService = recurringReservationService;
    }

    /**
     * A class whose time already passed cannot be cancelled: past that point
     * there is nothing left to cancel, and letting the row disappear would
     * remove the reservation a student might still want to review from (the
     * review itself survives via class_records regardless — see recordClass).
     */
    private static void requireNotAlreadyPast(final Reservation reservation) {
        if (!reservation.getTimeEnd().isAfter(OffsetDateTime.now())) {
            throw new ReservationAlreadyPastException(reservation.getReservationId());
        }
    }

    @Transactional
    @Override
    public Reservation createReservation(
            final long tutorId,
            final long studentId,
            final Language language,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd
    ) {
        // Serialize concurrent bookings for this tutor: the overlap check and
        // the insert below must be atomic, and a row lock on the tutor is the
        // portable way to get that (no EXCLUDE constraint on the HSQLDB the
        // tests run on).
        reservationDao.lockForBooking(tutorId);

        final Tutor tutor = tutorService.getPublishedById(tutorId);

        if (tutor.getUser().getUserId() == studentId) {
            throw new ReservationSelfBookingException(tutorId);
        }

        if (timeStart.isBefore(OffsetDateTime.now())) {
            throw new ReservationInThePastException(tutorId);
        }

        // Resolve the tutor's offer for the requested language; reject it outright
        // instead of silently falling back to whichever language happens to be first.
        final TutorLanguage offer = tutor.getLanguages().stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .orElseThrow(() -> new TutorLanguageNotOfferedException(tutorId, language));

        // The whole span has to be inside the agenda the tutor published.
        // The client only paints the grid; the booked hours are decided here.
        if (!coversSpan(tutor, timeStart, timeEnd)) {
            throw new ReservationOutsideAvailabilityException(tutorId);
        }

        // Cap how many unanswered requests this student can pile up against
        // this same tutor: without this, one student could occupy the
        // tutor's whole agenda with requests that are never resolved.
        if (reservationDao.countPendingByTutorAndStudent(tutorId, studentId) >= MAX_PENDING_PER_STUDENT_TUTOR) {
            throw new ReservationTooManyPendingRequestsException(tutorId);
        }

        if (reservationDao.hasOverlappingReservation(tutorId, timeStart, timeEnd)) {
            throw new ReservationConflictException(tutorId);
        }

        final ZonedDateTime startInUtc = timeStart.atZoneSameInstant(ZoneOffset.UTC);
        final ZonedDateTime endInUtc = timeEnd.atZoneSameInstant(ZoneOffset.UTC);
        final short weekdayUtc = (short) (startInUtc.getDayOfWeek().getValue() - 1);
        final LocalDate dateInUtc = startInUtc.toLocalDate();
        final LocalTime slotStartUtc = startInUtc.toLocalTime();
        final LocalTime slotEndUtc = WeeklyTimeRange.endTimeOf(startInUtc, endInUtc);
        if (recurringReservationService.hasOverlappingRecurringReservationOnDate(tutorId, dateInUtc, weekdayUtc,
                slotStartUtc, slotEndUtc)) {
            throw new ReservationConflictException(tutorId);
        }

        // Nothing outside the tutor's allowed advance days window may be booked.
        final LocalDate today = LocalDate.now();
        final LocalDate minBookingDate = today.plusDays(tutor.getMinAdvanceDays());
        final LocalDate maxBookingDate = today.plusDays(tutor.getMaxAdvanceDays());
        final LocalDate classDate = timeStart.toLocalDate();
        if (classDate.isBefore(minBookingDate) || classDate.isAfter(maxBookingDate)) {
            throw new ReservationOutsideBookingWindowException(tutorId);
        }

        final User student = userService.findById(studentId)
                .orElseThrow(() -> new UserNotFoundException(studentId));

        final BigDecimal price = offer.getHourlyRate();
        final String currency = offer.getCurrency();
        final Long availabilityId = null;

        // Persist the reservation, pending the tutor's decision. No email
        // goes out here: the tutor accepts or declines it from their "my
        // classes" tab, and that is what triggers the first notification.
        final Reservation reservation = reservationDao.create(
                tutor,
                student,
                language,
                availabilityId,
                timeStart,
                timeEnd,
                price,
                currency
        );

        LOGGER.info("Reservation created: id={}, tutorId={}, studentId={}", reservation.getReservationId(), tutorId, student.getUserId());

        // Why the student wants this language, if they said so on their profile
        // for it specifically -- not their goal for any other language they study.
        final String goal = userService.getLanguages(studentId).stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .map(StudentLanguage::getGoal)
                .orElse(null);

        // sending it right here would still fire the mail on a rollback.
        emailService.sendReservationMadeTutorEmail(student, tutor.getUser(), reservation, goal);
        notificationService.notifyReservationRequested(reservation);
        
        return reservation;
    }

    @Scheduled(fixedRate = EXPIRE_PENDING_SWEEP_FIXED_RATE_MS)
    @Transactional
    @Override
    public int expireStalePendingReservations() {
        final OffsetDateTime cutoff = OffsetDateTime.now().minusHours(Reservation.PENDING_EXPIRATION_HOURS);
        // Read (and locked) first: the requests told about are exactly the ones deleted below.
        notificationService.notifyRequestsExpired(reservationDao.findStalePending(cutoff));
        final int expired = reservationDao.expireStalePendingReservations(cutoff);
        if (expired > 0) {
            LOGGER.info("Expired {} stale pending reservation(s) older than {}h", expired, Reservation.PENDING_EXPIRATION_HOURS);
        }
        return expired;
    }

    @Scheduled(cron = Tutor.NOTIFICATION_SCHEDULE, zone = "UTC")
    @Transactional
    @Override
    public int notifyNextDayReservations() {    
        final OffsetDateTime from = LocalDate.now(ZoneOffset.UTC).plusDays(1)
            .atStartOfDay().atOffset(ZoneOffset.UTC);
        final OffsetDateTime to = from.plusDays(1);

        int notified = 0;
        int page = 1;
        PageDTO<Reservation> result;

        do {
            result = reservationDao.findConfirmedBetween(from, to, page, NotificationService.NOTIFICATION_PAGE_SIZE);

            for (final Reservation reservation : result.getItems()) {
                // Send a mail to each of them, but only if they have the option enabled
                if (reservation.getStudent().isReminderMailsEnabled()) {
                    emailService.sendReminderEmail(reservation, reservation.getStudent(), reservation.getTutor().getUser());
                }

                if (reservation.getTutor().getUser().isReminderMailsEnabled()) {
                    emailService.sendReminderEmail(reservation, reservation.getTutor().getUser(), reservation.getStudent());
                }
                notified++;
            }
            notificationService.notifyReminders(result.getItems());
            page++;
        } while (result.isHasNext());

        LOGGER.info("Queued next-day reminders for {} reservations", notified);
        return notified;
    }

    @Scheduled(fixedRate = REVIEW_PROMPT_SWEEP_FIXED_RATE_MS)
    @Transactional
    @Override
    public int notifyCompletedClasses() {
        final OffsetDateTime now = OffsetDateTime.now();
        int invited = 0;
        List<ClassRecord> batch;

        do {
            batch = reservationDao.findCompletedAwaitingReviewPrompt(now, NotificationService.NOTIFICATION_PAGE_SIZE);
            notificationService.notifyClassesCompleted(batch);
            reservationDao.markReviewPrompted(batch, now);
            invited += batch.size();
        } while (batch.size() == NotificationService.NOTIFICATION_PAGE_SIZE);

        if (invited > 0) {
            LOGGER.info("Invited students to review {} completed class(es)", invited);
        }
        return invited;
    }

    @Transactional(readOnly = true)
    @Override
    public Reservation getById(final long reservationId) {
        return reservationDao.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }

    /**
     * Only the reservations that touch those seven days are fetched: the grid
     * has dates, so a class three weeks out has no business painting this
     * week's Monday busy.
     */
    @Transactional(readOnly = true)
    @Override
    public WeeklyGrid getBookedGrid(final long tutorId, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay);
        final List<Reservation> taken = reservationDao.findActiveByTutorIdBetween(
                tutorId, grid.getStart(), grid.getEnd());
        for (final Reservation reservation : taken) {
            grid.mark(reservation.getTimeStart(), reservation.getTimeEnd());
        }
        return grid;
    }

    /**
     * getBookedGrid is called on this, so it skips the proxy: it runs inside
     * this method's own read-only transaction, which is what both reads need.
     */
    @Transactional(readOnly = true)
    @Override
    public BookingCalendarDTO getBookingCalendar(final long tutorId, final Long viewerId, final ZoneId zone) {
        return getBookingCalendar(tutorId, viewerId, zone, null);
    }

    private boolean hasAnyAvailableSlot(final WeeklyGrid availability) {
        final boolean[][] cells = availability.getCells();
        for (int day = 0; day < Tutor.DAYS_PER_WEEK; day++) {
            for (int slot = 0; slot < Tutor.SLOTS_PER_DAY; slot++) {
                if (cells[day][slot]) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasBookableSlot(final WeeklyGrid availability, final WeeklyGrid booked, final WeeklyGrid effectiveRecurring) {
        final boolean[][] availCells = availability.getCells();
        final boolean[][] bookedCells = booked.getCells();
        final boolean[][] recurringCells = effectiveRecurring.getCells();
        for (int day = 0; day < Tutor.DAYS_PER_WEEK; day++) {
            for (int slot = 0; slot < Tutor.SLOTS_PER_DAY; slot++) {
                if (availCells[day][slot] && !bookedCells[day][slot] && !recurringCells[day][slot]) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isWeekBookable(final Tutor tutor, final long tutorId, final ZoneId zone,
                                   final LocalDate weekMonday, final LocalDate minBookingDate, final LocalDate maxBookingDate) {
        final WeeklyGrid availability = tutor.agendaFor(zone, weekMonday, minBookingDate, maxBookingDate);
        if (!hasAnyAvailableSlot(availability)) {
            return false;
        }
        final WeeklyGrid singleBooked = getBookedGrid(tutorId, zone, weekMonday);
        final WeeklyGrid effectiveRecurring = recurringReservationService.getEffectiveRecurringBookedGrid(tutorId, zone, weekMonday);
        return hasBookableSlot(availability, singleBooked, effectiveRecurring);
    }

    @Transactional(readOnly = true)
    @Override
    public BookingCalendarDTO getBookingCalendar(final long tutorId, final Long viewerId, final ZoneId zone, final LocalDate requestedWeek) {
        final Tutor tutor = tutorService.getVisibleById(tutorId, viewerId);
        final LocalDate today = LocalDate.now(zone);
        final LocalDate minBookingDate = today.plusDays(tutor.getMinAdvanceDays());
        final LocalDate maxBookingDate = today.plusDays(tutor.getMaxAdvanceDays());

        final LocalDate firstValidWeekMonday = minBookingDate.minusDays(minBookingDate.getDayOfWeek().getValue() - 1);
        final LocalDate lastValidWeekMonday = maxBookingDate.minusDays(maxBookingDate.getDayOfWeek().getValue() - 1);

        LocalDate selectedWeekMonday = null;
        if (requestedWeek != null) {
            LocalDate normalized = requestedWeek.minusDays(requestedWeek.getDayOfWeek().getValue() - 1);
            if (normalized.isBefore(firstValidWeekMonday)) {
                normalized = firstValidWeekMonday;
            } else if (normalized.isAfter(lastValidWeekMonday)) {
                normalized = lastValidWeekMonday;
            }
            selectedWeekMonday = normalized;
        } else {
            // Find the first week with at least one bookable slot
            for (LocalDate w = firstValidWeekMonday; !w.isAfter(lastValidWeekMonday); w = w.plusWeeks(1)) {
                if (isWeekBookable(tutor, tutorId, zone, w, minBookingDate, maxBookingDate)) {
                    selectedWeekMonday = w;
                    break;
                }
            }
            if (selectedWeekMonday == null) {
                selectedWeekMonday = firstValidWeekMonday;
            }
        }

        LocalDate prevWeekMonday = null;
        for (LocalDate w = selectedWeekMonday.minusWeeks(1); !w.isBefore(firstValidWeekMonday); w = w.minusWeeks(1)) {
            if (isWeekBookable(tutor, tutorId, zone, w, minBookingDate, maxBookingDate)) {
                prevWeekMonday = w;
                break;
            }
        }

        LocalDate nextWeekMonday = null;
        for (LocalDate w = selectedWeekMonday.plusWeeks(1); !w.isAfter(lastValidWeekMonday); w = w.plusWeeks(1)) {
            if (isWeekBookable(tutor, tutorId, zone, w, minBookingDate, maxBookingDate)) {
                nextWeekMonday = w;
                break;
            }
        }

        final WeeklyGrid availability = tutor.agendaFor(zone, selectedWeekMonday, minBookingDate, maxBookingDate);
        final WeeklyGrid singleBooked = getBookedGrid(tutorId, zone, selectedWeekMonday);
        final WeeklyGrid recurringBooked = recurringReservationService.getRecurringBookedGrid(tutorId, zone, selectedWeekMonday);
        final WeeklyGrid effectiveRecurringBooked = recurringReservationService.getEffectiveRecurringBookedGrid(tutorId, zone, selectedWeekMonday);

        final List<LocalDate> recurringDates = new ArrayList<>(Tutor.DAYS_PER_WEEK);
        for (short day = 0; day < Tutor.DAYS_PER_WEEK; day++) {
            recurringDates.add(recurringReservationService.calculateFirstClassDate(day, tutor.getMinAdvanceDays(), zone));
        }

        return new BookingCalendarDTO(tutor, availability, singleBooked, recurringBooked, effectiveRecurringBooked,
                selectedWeekMonday, prevWeekMonday, nextWeekMonday, recurringDates);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Reservation> getByStudentId(final long studentId, final int page, final int pageSize) {
        return reservationDao.findByStudentId(studentId, page, pageSize);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Reservation> getByTutorId(final long tutorId, final int page,
                                                                          final int pageSize,
                                                                          final ReservationState stateFilter) {
        return reservationDao.findByTutorId(tutorId, page, pageSize, stateFilter);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> findActiveByTutorFrom(final long tutorId, final OffsetDateTime from) {
        return reservationDao.findActiveByTutorIdFrom(tutorId, from);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> findByUserBetween(final User user, final OffsetDateTime from, final OffsetDateTime to,
                                               final ReservationState state, final CalendarRole role) {
        return reservationDao.findByUserBetween(user, from, to, state, role);
    }

    /**
     * Cancelling (by either party) deletes the row outright rather than
     * marking it {@code CANCELLED}: a cancelled class is not kept around, it
     * is gone. Both parties still hear about it, by email, before the row
     * disappears from their own "my classes" tab.
     */
    @Transactional
    @Override
    public Reservation cancelByTutor(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        if (reservation.getState() == ReservationState.CONFIRMED) {
            requireNotAlreadyPast(reservation);
        }
        // Before the delete: the type (declined vs cancelled) depends on the state it has now.
        notificationService.notifyReservationCancelledByTutor(reservation);
        reservationDao.delete(reservationId);
        reservationDao.deleteClassRecordIfUpcoming(reservationId, OffsetDateTime.now());
        LOGGER.info("Reservation cancelled by tutor: id={}", reservationId);

        final User student = userService.findById(reservation.getStudent().getUserId())
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        final Tutor tutor = tutorService.getById(reservation.getTutor().getId());
        emailService.sendReservationCancelledStudentEmail(student, tutor.getUser(), reservation);

        return reservation;
    }

    @Transactional
    @Override
    public Reservation cancelByStudent(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        if (reservation.getState() == ReservationState.CONFIRMED) {
            requireNotAlreadyPast(reservation);
        }
        notificationService.notifyReservationCancelledByStudent(reservation);
        reservationDao.delete(reservationId);
        reservationDao.deleteClassRecordIfUpcoming(reservationId, OffsetDateTime.now());
        LOGGER.info("Reservation cancelled by student: id={}", reservationId);

        final User student = userService.findById(reservation.getStudent().getUserId())
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        final Tutor tutor = tutorService.getById(reservation.getTutor().getId());
        emailService.sendReservationCancelledTutorEmail(student, tutor.getUser(), reservation);

        return reservation;
    }

    @Transactional
    @Override
    public Reservation confirmReservation(final long reservationId) {
        final Reservation reservation = getById(reservationId);

        if (reservation.getState() != ReservationState.CONFIRMED) {
            // A concurrent cancel or the stale-PENDING sweep can remove or
            // change this row between the read above and this write: a 0-row
            // update means there is nothing left to confirm, so nothing gets
            // recorded and no email goes out for it.
            if (reservationDao.confirm(reservationId) == 0) {
                throw new ReservationNotFoundException(reservationId);
            }
            reservationDao.recordClass(reservation);
            LOGGER.info("Reservation confirmed: id={}", reservationId);

            // Notify the student only on initial confirmation, with the
            // tutor's contact details so they can coordinate the class.
            final User student = userService.findById(reservation.getStudent().getUserId())
                    .orElseThrow(() -> new ReservationNotFoundException(reservationId));
            final Tutor tutor = tutorService.getById(reservation.getTutor().getId());
            emailService.sendReservationConfirmedStudentEmail(student, tutor.getUser(), reservation);
            notificationService.notifyReservationConfirmed(reservation);
        }

        return reservation;
    }

    @Transactional(readOnly = true)
    @Override
    public boolean hasCompletedClassWith(final long studentId, final long tutorId) {
        return reservationDao.hasCompletedClass(studentId, tutorId, OffsetDateTime.now());
    }

    /**
     * True when one range of the tutor's published agenda covers the whole
     * {@code [start, end)} span. The client only paints the agenda; what can be
     * booked is decided here.
     *
     * The span is an instant pair and the agenda is wall clock, so both ends are
     * read in the tutor's zone. A span is refused when it is empty or inverted,
     * when it is not aligned to the 30' grid, or when it leaves the day it starts
     * on; ending at midnight of the next day is the one exception.
     */
    private static boolean coversSpan(final Tutor tutor, final OffsetDateTime start, final OffsetDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return false;
        }
        final ZonedDateTime from = start.atZoneSameInstant(tutor.getTimezone());
        final ZonedDateTime to = end.atZoneSameInstant(tutor.getTimezone());
        if (from.getSecond() != 0 || from.getNano() != 0) {
            return false;
        }
        final int fromMinutes = WeeklyTimeRange.minutesOf(from.toLocalTime());
        final int toMinutes = spanEndMinutes(from, to);
        if (toMinutes < 0
                || fromMinutes % Tutor.SLOT_MINUTES != 0
                || toMinutes % Tutor.SLOT_MINUTES != 0) {
            return false;
        }

        final int weekday = from.getDayOfWeek().getValue() - 1;
        return tutor.getAvailability().stream().anyMatch(range ->
                range.getWeekday() == weekday
                        && WeeklyTimeRange.minutesOf(range.getTimeStart()) <= fromMinutes
                        && toMinutes <= WeeklyTimeRange.minutesOf(range.getTimeEnd()));
    }

    /** End of the span in minutes from the start of its day, or -1 if it spills over. */
    private static int spanEndMinutes(final ZonedDateTime start, final ZonedDateTime end) {
        if (end.getSecond() != 0 || end.getNano() != 0) {
            return -1;
        }
        final int endMinutes = WeeklyTimeRange.minutesOf(end.toLocalTime());
        if (start.toLocalDate().equals(end.toLocalDate())) {
            return endMinutes;
        }
        return end.toLocalDate().equals(start.toLocalDate().plusDays(1)) && endMinutes == 0
                ? Tutor.MINUTES_PER_DAY
                : -1;
    }

    /** The tutor's published agenda, read on the wall clock of the viewer's zone. */
    private static WeeklyGrid agendaFor(final Tutor tutor, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid agenda = new WeeklyGrid(zone, firstDay);
        for (final WeeklyTimeRange range : tutor.getAvailability()) {
            agenda.mark(range, tutor.getTimezone());
        }
        return agenda;
    }
}
