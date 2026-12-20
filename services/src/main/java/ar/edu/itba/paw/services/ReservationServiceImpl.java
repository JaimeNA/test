package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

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
import ar.edu.itba.paw.model.NotificationCategory;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.SlotDTO;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.TutorLanguage;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.CalendarRole;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.StudentLanguage;
import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.WeeklyGrid;
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
import ar.edu.itba.paw.model.exceptions.ReservationConflictException;
import ar.edu.itba.paw.model.exceptions.ReservationInThePastException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationSelfBookingException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideAvailabilityException;
import ar.edu.itba.paw.model.exceptions.ReservationOutsideBookingWindowException;
import ar.edu.itba.paw.model.exceptions.ReservationTooManyPendingRequestsException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotOfferedException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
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
            long tutorId,
            final User student,
            final Language language,
            final OffsetDateTime timeStart,
            final OffsetDateTime timeEnd
    ) {
        final Tutor tutor = tutorService.getPublishedById(tutorId);

        // Serialize concurrent bookings for this tutor: the overlap check and
        // the insert below must be atomic, and a row lock on the tutor is the
        // portable way to get that (no EXCLUDE constraint on the HSQLDB the
        // tests run on).
        reservationDao.lockForBooking(tutor);

        if (!tutor.isPublished()) {
            throw new TutorNotFoundException(tutor.getId());
        }
        if (tutor.getUser().equals(student)) {
            throw new ReservationSelfBookingException(tutor.getId());
        }
        if (timeStart.isBefore(OffsetDateTime.now())) {
            throw new ReservationInThePastException(tutor.getId());
        }

        // Resolve the tutor's offer for the requested language; reject it outright
        // instead of silently falling back to whichever language happens to be first.
        final TutorLanguage offer = tutor.findLanguage(language)
                .orElseThrow(() -> new TutorLanguageNotOfferedException(tutor.getId(), language));

        requireBookable(tutor, student, timeStart, timeEnd);

        // Persist the reservation, pending the tutor's decision. No email
        // goes out here: the tutor accepts or declines it from their "my
        // classes" tab, and that is what triggers the first notification.
        final Reservation reservation = reservationDao.create(
                tutor, student, language, timeStart, timeEnd, offer.getHourlyRate(), offer.getCurrency());

        LOGGER.info("Reservation created: id={}, tutorId={}, studentId={}",
                reservation.getReservationId(), tutor.getId(), student.getUserId());

        if (tutor.getUser().wantsNotification(NotificationCategory.RESERVATIONS)) {
            emailService.sendReservationMadeTutorEmail(student, tutor.getUser(), reservation, goalOf(student, language));
            notificationService.notifyReservationRequested(reservation);
        }

        return reservation;
    }

    /**
     * Why the student wants this language, if they said so on their profile
     * for it specifically -- not their goal for any other language they study.
     */
    private String goalOf(final User student, final Language language) {
        return userService.getLanguages(student.getUserId()).stream()
                .filter(l -> l.getLanguage() == language)
                .findFirst()
                .map(StudentLanguage::getGoal)
                .orElse(null);
    }

    /**
     * What decides whether the span can be booked at all: it has to lie inside the agenda the tutor
     * published, outside the student's cap of open requests and every active (single or weekly)
     * reservation, and inside the tutor's advance booking window.
     */
    private void requireBookable(final Tutor tutor, final User student, final OffsetDateTime timeStart,
                                 final OffsetDateTime timeEnd) {
        // The whole span has to be inside the agenda the tutor published.
        // The client only paints the grid; the booked hours are decided here.
        if (!coversSpan(tutor, timeStart, timeEnd)) {
            throw new ReservationOutsideAvailabilityException(tutor.getId());
        }

        // Cap how many unanswered requests this student can pile up against
        // this same tutor: without this, one student could occupy the
        // tutor's whole agenda with requests that are never resolved.
        if (reservationDao.countPendingByTutorAndStudent(tutor, student) >= MAX_PENDING_PER_STUDENT_TUTOR) {
            throw new ReservationTooManyPendingRequestsException(tutor.getId());
        }

        if (reservationDao.hasOverlappingReservation(tutor, timeStart, timeEnd)
                || overlapsWeeklyReservation(tutor, timeStart, timeEnd)) {
            throw new ReservationConflictException(tutor.getId());
        }

        // Nothing outside the tutor's allowed advance days window may be booked.
        final LocalDate today = LocalDate.now(tutor.getTimezone());
        final LocalDate classDate = timeStart.atZoneSameInstant(tutor.getTimezone()).toLocalDate();
        if (classDate.isBefore(firstBookableDate(tutor, today)) || classDate.isAfter(lastBookableDate(tutor, today))) {
            throw new ReservationOutsideBookingWindowException(tutor.getId());
        }
    }

    /**
     * The booking window opens on this date. Like the agenda, its dates are read on the tutor's
     * clock: on the server's or the student's, the same class would fall on another date depending on
     * who asks, and the slots on offer would not be the ones a booking accepts.
     */
    private static LocalDate firstBookableDate(final Tutor tutor, final LocalDate today) {
        return today.plusDays(tutor.getMinAdvanceDays());
    }

    /** The booking window closes after this date; see {@link #firstBookableDate}. */
    private static LocalDate lastBookableDate(final Tutor tutor, final LocalDate today) {
        return today.plusDays(tutor.getMaxAdvanceDays());
    }

    private boolean overlapsWeeklyReservation(final Tutor tutor, final OffsetDateTime timeStart,
                                              final OffsetDateTime timeEnd) {
        final ZonedDateTime startInUtc = timeStart.atZoneSameInstant(ZoneOffset.UTC);
        final ZonedDateTime endInUtc = timeEnd.atZoneSameInstant(ZoneOffset.UTC);
        final short weekdayUtc = (short) (startInUtc.getDayOfWeek().getValue() - 1);
        return recurringReservationService.hasOverlappingRecurringReservationOnDate(tutor, startInUtc.toLocalDate(),
                weekdayUtc, startInUtc.toLocalTime(), WeeklyTimeRange.endTimeOf(startInUtc, endInUtc));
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
                // Send a mail to each of them, but only if they have reminders enabled
                if (reservation.getStudent().wantsNotification(NotificationCategory.REMINDERS)) {
                    emailService.sendReminderEmail(reservation, reservation.getStudent(), reservation.getTutor().getUser());
                }

                if (reservation.getTutor().getUser().wantsNotification(NotificationCategory.REMINDERS)) {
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
    public WeeklyGrid getBookedGrid(final Tutor tutor, final ZoneId zone, final LocalDate firstDay) {
        final WeeklyGrid grid = new WeeklyGrid(zone, firstDay);
        final List<Reservation> taken = reservationDao.findActiveByTutorBetween(tutor, grid.getStart(), grid.getEnd());
        for (final Reservation reservation : taken) {
            grid.mark(reservation.getTimeStart(), reservation.getTimeEnd());
        }
        return grid;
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

    private boolean isWeekBookable(final Tutor tutor, final List<WeeklyTimeRange> currentAvailability,
                                   final ZoneId zone, final LocalDate weekMonday,
                                   final LocalDate minBookingDate, final LocalDate maxBookingDate) {
        final WeeklyGrid availability = tutor.agendaFor(currentAvailability, zone, weekMonday, minBookingDate, maxBookingDate);
        if (!hasAnyAvailableSlot(availability)) {
            return false;
        }
        final WeeklyGrid singleBooked = getBookedGrid(tutor, zone, weekMonday);
        final WeeklyGrid effectiveRecurring = recurringReservationService.getEffectiveRecurringBookedGrid(tutor, zone, weekMonday);
        return hasBookableSlot(availability, singleBooked, effectiveRecurring);
    }

    /**
     * getBookedGrid is called on this, so it skips the proxy: it runs inside
     * this method's own read-only transaction, which is what all the reads need.
     */
    @Transactional(readOnly = true)
    @Override
    public BookingCalendarDTO getBookingCalendar(final Tutor tutor, final ZoneId zone, final LocalDate requestedWeek) {
        final List<WeeklyTimeRange> currentAvailability = tutorService.getCurrentAvailability(tutor.getId());
        final LocalDate today = LocalDate.now(zone);
        final LocalDate minBookingDate = today.plusDays(tutor.getMinAdvanceDays());
        final LocalDate maxBookingDate = today.plusDays(tutor.getMaxAdvanceDays());
        final LocalDate firstValidWeekMonday = mondayOf(minBookingDate);
        final LocalDate lastValidWeekMonday = mondayOf(maxBookingDate);
        final Predicate<LocalDate> bookable = week ->
                isWeekBookable(tutor, currentAvailability, zone, week, minBookingDate, maxBookingDate);

        final LocalDate selectedWeekMonday;
        if (requestedWeek != null) {
            final LocalDate requestedMonday = mondayOf(requestedWeek);
            selectedWeekMonday = requestedMonday.isBefore(firstValidWeekMonday) ? firstValidWeekMonday
                    : requestedMonday.isAfter(lastValidWeekMonday) ? lastValidWeekMonday : requestedMonday;
        } else {
            final LocalDate firstBookable = findBookableWeek(firstValidWeekMonday, 1, lastValidWeekMonday, bookable);
            selectedWeekMonday = firstBookable != null ? firstBookable : firstValidWeekMonday;
        }
        final LocalDate prevWeekMonday =
                findBookableWeek(selectedWeekMonday.minusWeeks(1), -1, firstValidWeekMonday, bookable);
        final LocalDate nextWeekMonday =
                findBookableWeek(selectedWeekMonday.plusWeeks(1), 1, lastValidWeekMonday, bookable);

        final WeeklyGrid availability =
                tutor.agendaFor(currentAvailability, zone, selectedWeekMonday, minBookingDate, maxBookingDate);
        final WeeklyGrid singleBooked = getBookedGrid(tutor, zone, selectedWeekMonday);
        final WeeklyGrid recurringBooked = recurringReservationService.getRecurringBookedGrid(tutor, zone, selectedWeekMonday);
        final WeeklyGrid effectiveRecurringBooked =
                recurringReservationService.getEffectiveRecurringBookedGrid(tutor, zone, selectedWeekMonday);

        final List<LocalDate> recurringDates = new ArrayList<>(Tutor.DAYS_PER_WEEK);
        for (short day = 0; day < Tutor.DAYS_PER_WEEK; day++) {
            recurringDates.add(recurringReservationService.calculateFirstClassDate(day, tutor.getMinAdvanceDays(), zone));
        }

        return new BookingCalendarDTO(tutor, availability, singleBooked, recurringBooked, effectiveRecurringBooked,
                selectedWeekMonday, prevWeekMonday, nextWeekMonday, recurringDates);
    }

    private static LocalDate mondayOf(final LocalDate date) {
        return date.minusDays(date.getDayOfWeek().getValue() - 1);
    }

    /**
     * The first week from {@code from} (stepping {@code stepWeeks}, forwards or backwards, up to
     * {@code limit} inclusive) that has a bookable slot, or null if none does.
     */
    private static LocalDate findBookableWeek(final LocalDate from, final int stepWeeks, final LocalDate limit,
                                              final Predicate<LocalDate> bookable) {
        for (LocalDate week = from; stepWeeks > 0 ? !week.isAfter(limit) : !week.isBefore(limit);
             week = week.plusWeeks(stepWeeks)) {
            if (bookable.test(week)) {
                return week;
            }
        }
        return null;
    }

    /**
     * The grids are read on the tutor's clock, where their 30' blocks are the agenda's and the
     * booking check's. A grid holds seven dates, and a range of seven days that starts in the middle
     * of one touches an eighth: a second grid covers it. getBookedGrid is called on this, inside this
     * method's read-only transaction.
     */
    @Transactional(readOnly = true)
    @Override
    public List<SlotDTO> getSlots(final Tutor tutor, final OffsetDateTime from, final OffsetDateTime to) {
        final ZoneId zone = tutor.getTimezone();
        final LocalDate today = LocalDate.now(zone);
        final LocalDate firstBookable = firstBookableDate(tutor, today);
        final LocalDate lastBookable = lastBookableDate(tutor, today);
        final OffsetDateTime start = from != null ? from : firstBookable.atStartOfDay(zone).toOffsetDateTime();
        final OffsetDateTime end = to != null ? to : start.plusDays(MAX_SLOT_RANGE_DAYS);

        final List<WeeklyTimeRange> agenda = tutorService.getCurrentAvailability(tutor.getId());
        final List<SlotDTO> slots = new ArrayList<>();
        // The range ends before end: a range up to midnight has no block on the day that starts there.
        final LocalDate lastDay = end.minusNanos(1).atZoneSameInstant(zone).toLocalDate();
        for (LocalDate firstDay = start.atZoneSameInstant(zone).toLocalDate(); !firstDay.isAfter(lastDay);
             firstDay = firstDay.plusDays(Tutor.DAYS_PER_WEEK)) {
            final LocalDate gridLastDay = firstDay.plusDays(Tutor.DAYS_PER_WEEK - 1);
            if (!gridLastDay.isBefore(firstBookable) && !firstDay.isAfter(lastBookable)) {
                final WeeklyGrid offered = tutor.agendaFor(agenda, zone, firstDay, firstBookable, lastBookable);
                addSlots(slots, offered, getBookedGrid(tutor, zone, firstDay),
                        recurringReservationService.getEffectiveRecurringBookedGrid(tutor, zone, firstDay), start, end);
            }
        }
        // A grid's columns go Monday first, not in date order.
        slots.sort(Comparator.comparing(SlotDTO::getStart));
        return slots;
    }

    /** Adds every offered block of the grids that starts in {@code [start, end)}; a block either grid marks is taken. */
    private static void addSlots(final List<SlotDTO> slots, final WeeklyGrid offered, final WeeklyGrid booked,
                                 final WeeklyGrid recurringBooked, final OffsetDateTime start, final OffsetDateTime end) {
        for (int day = 0; day < Tutor.DAYS_PER_WEEK; day++) {
            for (int block = 0; block < Tutor.SLOTS_PER_DAY; block++) {
                if (!offered.getCells()[day][block]) {
                    continue;
                }
                final OffsetDateTime slotStart = ZonedDateTime.of(offered.dateOf(day),
                        LocalTime.ofSecondOfDay((long) block * WeeklyGrid.SLOT_SECONDS), offered.getZone())
                        .toOffsetDateTime();
                if (!slotStart.isBefore(start) && slotStart.isBefore(end)) {
                    final boolean taken = booked.getCells()[day][block] || recurringBooked.getCells()[day][block];
                    slots.add(new SlotDTO(slotStart, slotStart.plusMinutes(Tutor.SLOT_MINUTES), !taken));
                }
            }
        }
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Reservation> getByStudent(final User student, final int page, final int pageSize) {
        return reservationDao.findByStudent(student, page, pageSize);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Reservation> getByTutor(final User tutorUser, final int page, final int pageSize,
                                           final ReservationState stateFilter) {
        return reservationDao.findByTutor(tutorUser, page, pageSize, stateFilter);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Reservation> findActiveByTutorFrom(final Tutor tutor, final OffsetDateTime from,
                                                      final int page, final int pageSize) {
        return reservationDao.findActiveByTutorFrom(tutor, from, page, pageSize);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Reservation> findActiveByTutorBetween(final Tutor tutor, final OffsetDateTime from,
                                                         final OffsetDateTime to, final int page, final int pageSize) {
        return reservationDao.findActiveByTutorBetween(tutor, from, to, page, pageSize);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> findActiveByTutorBetween(final Tutor tutor, final OffsetDateTime from,
                                                      final OffsetDateTime to) {
        return reservationDao.findActiveByTutorBetween(tutor, from, to);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Reservation> findByUserBetween(final User user, final OffsetDateTime from, final OffsetDateTime to,
                                                  final ReservationState state, final CalendarRole role,
                                                  final int page, final int pageSize) {
        return reservationDao.findByUserBetween(user, from, to, state, role, page, pageSize);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> findByUserBetween(final User user, final OffsetDateTime from, final OffsetDateTime to,
                                               final ReservationState state, final CalendarRole role) {
        return reservationDao.findByUserBetween(user, from, to, state, role);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Reservation> findConflictingWithSeries(final RecurringReservation series) {
        return reservationDao.findConflictingWithSeries(series);
    }

    @Transactional(readOnly = true)
    @Override
    public Map<Long, List<Reservation>> findPendingRecurringConflicts(final User tutorUser,
                                                                      final OffsetDateTime until) {
        return reservationDao.findPendingRecurringConflicts(tutorUser, until);
    }

    /**
     * Cancelling (by either party) deletes the row outright: there is no
     * cancelled state, a cancelled class is not kept around, it is gone.
     * Both parties still hear about it, by email, before the row disappears
     * from their own "my classes" tab.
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
        reservationDao.delete(reservation);
        reservationDao.deleteClassRecordIfUpcoming(reservation, OffsetDateTime.now());
        LOGGER.info("Reservation cancelled by tutor: id={}", reservation.getReservationId());

        if (reservation.getStudent().wantsNotification(NotificationCategory.CANCELLATIONS)) {
            emailService.sendReservationCancelledStudentEmail(
                    reservation.getStudent(), reservation.getTutor().getUser(), reservation);
        }

        return reservation;
    }

    @Transactional
    @Override
    public List<Reservation> cancelAllByTutor(final List<Reservation> reservations) {
        if (reservations.isEmpty()) {
            return reservations;
        }
        reservations.stream()
                .filter(reservation -> reservation.getState() == ReservationState.CONFIRMED)
                .forEach(ReservationServiceImpl::requireNotAlreadyPast);
        // Before the delete: the type (declined vs cancelled) depends on the state it has now.
        reservations.forEach(notificationService::notifyReservationCancelledByTutor);
        reservationDao.deleteAll(reservations);
        reservationDao.deleteClassRecordsIfUpcoming(reservations, OffsetDateTime.now());
        LOGGER.info("{} reservation(s) cancelled by tutor", reservations.size());

        reservations.stream()
                .filter(reservation -> reservation.getStudent().wantsNotification(NotificationCategory.CANCELLATIONS))
                .forEach(reservation -> emailService.sendReservationCancelledStudentEmail(
                        reservation.getStudent(), reservation.getTutor().getUser(), reservation));

        return reservations;
    }

    @Transactional
    @Override
    public Reservation cancelByStudent(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        if (reservation.getState() == ReservationState.CONFIRMED) {
            requireNotAlreadyPast(reservation);
        }

        // Touch the lazy associations so they're loaded before the delete
        final User student = reservation.getStudent();
        final User tutorUser = reservation.getTutor().getUser();
        final Reservation copy = new Reservation(reservation);

        reservationDao.delete(reservation);
        reservationDao.deleteClassRecordIfUpcoming(reservation, OffsetDateTime.now());
        LOGGER.info("Reservation cancelled by student: id={}", reservation.getReservationId());

        if (tutorUser.wantsNotification(NotificationCategory.CANCELLATIONS)) {
            notificationService.notifyReservationCancelledByStudent(copy);
            emailService.sendReservationCancelledTutorEmail(
                    student, tutorUser, copy);
        }

        return reservation;
    }

    @Transactional
    @Override
    public Reservation confirmReservation(final long reservationId) {
        final Reservation reservation = getById(reservationId);
        if (reservation.getState() != ReservationState.CONFIRMED) {
            // A concurrent cancel or the stale-PENDING sweep can remove or
            // change this row between the caller's read and this write: a 0-row
            // update means there is nothing left to confirm, so nothing gets
            // recorded and no email goes out for it.
            if (reservationDao.confirm(reservation) == 0) {
                throw new ReservationNotFoundException(reservation.getReservationId());
            }
            reservationDao.recordClass(reservation);
            LOGGER.info("Reservation confirmed: id={}", reservation.getReservationId());

            // Notify the student only on initial confirmation, with the
            // tutor's contact details so they can coordinate the class.
            if (reservation.getStudent().wantsNotification(NotificationCategory.RESERVATIONS)) {
                emailService.sendReservationConfirmedStudentEmail(
                        reservation.getStudent(), reservation.getTutor().getUser(), reservation);
            }
            notificationService.notifyReservationConfirmed(reservation);
        }

        return reservation;
    }

    @Transactional
    @Override
    public Reservation updateClassInfo(final long reservationId, final String classInfo) {
        final Reservation reservation = getById(reservationId);
        reservationDao.updateClassInfo(reservation, classInfo);
        LOGGER.info("Reservation class info updated: id={}", reservation.getReservationId());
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
    private boolean coversSpan(final Tutor tutor, final OffsetDateTime start, final OffsetDateTime end) {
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
        return tutorService.getCurrentAvailability(tutor.getId()).stream().anyMatch(range ->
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
}
