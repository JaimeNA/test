package ar.edu.itba.paw.services;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.ClassRecord;
import ar.edu.itba.paw.model.Notification;
import ar.edu.itba.paw.model.NotificationType;
import ar.edu.itba.paw.model.RecurringReservation;
import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.ReservationState;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.exceptions.NotificationNotFoundException;
import ar.edu.itba.paw.persistence.NotificationDao;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final NotificationDao notificationDao;

    @Autowired
    public NotificationServiceImpl(final NotificationDao notificationDao) {
        this.notificationDao = notificationDao;
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReservationRequested(final Reservation reservation) {
        return createOne(new Notification(reservation.getTutor().getUser(), reservation.getStudent(),
                NotificationType.RESERVATION_REQUESTED, reservation));
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReservationRequested(final RecurringReservation recurringReservation) {
        return createOne(new Notification(recurringReservation.getTutor().getUser(), recurringReservation.getStudent(),
                NotificationType.RESERVATION_REQUESTED, recurringReservation));
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReservationConfirmed(final Reservation reservation) {
        return createOne(new Notification(reservation.getStudent(), reservation.getTutor().getUser(),
                NotificationType.RESERVATION_CONFIRMED, reservation));
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReservationConfirmed(final RecurringReservation recurringReservation) {
        return createOne(new Notification(recurringReservation.getStudent(), recurringReservation.getTutor().getUser(),
                NotificationType.RESERVATION_CONFIRMED, recurringReservation));
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReservationCancelledByTutor(final Reservation reservation) {
        return createOne(new Notification(reservation.getStudent(), reservation.getTutor().getUser(),
                cancelledByTutorType(reservation.getState()), reservation));
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReservationCancelledByTutor(final RecurringReservation recurringReservation) {
        return createOne(new Notification(recurringReservation.getStudent(), recurringReservation.getTutor().getUser(),
                cancelledByTutorType(recurringReservation.getState()), recurringReservation));
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReservationCancelledByStudent(final Reservation reservation) {
        return createOne(new Notification(reservation.getTutor().getUser(), reservation.getStudent(),
                NotificationType.RESERVATION_CANCELLED_BY_STUDENT, reservation));
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReservationCancelledByStudent(final RecurringReservation recurringReservation) {
        return createOne(new Notification(recurringReservation.getTutor().getUser(), recurringReservation.getStudent(),
                NotificationType.RESERVATION_CANCELLED_BY_STUDENT, recurringReservation));
    }

    @Transactional
    @Override
    public List<Notification> notifyReminders(final List<Reservation> reservations) {
        final List<Notification> created = new ArrayList<>();
        for (final Reservation reservation : reservations) {
            final User tutor = reservation.getTutor().getUser();
            created.add(new Notification(reservation.getStudent(), tutor,
                    NotificationType.RESERVATION_REMINDER_STUDENT, reservation));
            created.add(new Notification(tutor, reservation.getStudent(),
                    NotificationType.RESERVATION_REMINDER_TUTOR, reservation));
        }
        return createAll(created);
    }

    @Transactional
    @Override
    public List<Notification> notifyRecurringReminders(final List<RecurringReservation> recurringReservations,
                                                       final LocalDate date) {
        final List<Notification> created = new ArrayList<>();
        for (final RecurringReservation series : recurringReservations) {
            final User tutor = series.getTutor().getUser();
            final OffsetDateTime classTime = date.atTime(series.getTimeStart()).atOffset(ZoneOffset.UTC);
            created.add(new Notification(series.getStudent(), tutor,
                    NotificationType.RESERVATION_REMINDER_STUDENT, series, classTime));
            created.add(new Notification(tutor, series.getStudent(),
                    NotificationType.RESERVATION_REMINDER_TUTOR, series, classTime));
        }
        return createAll(created);
    }

    @Transactional
    @Override
    public List<Notification> notifyRequestsExpired(final List<Reservation> reservations) {
        final List<Notification> created = new ArrayList<>();
        for (final Reservation reservation : reservations) {
            final User tutor = reservation.getTutor().getUser();
            created.add(new Notification(reservation.getStudent(), tutor,
                    NotificationType.REQUEST_EXPIRED_STUDENT, reservation));
            created.add(new Notification(tutor, reservation.getStudent(),
                    NotificationType.REQUEST_EXPIRED_TUTOR, reservation));
        }
        return createAll(created);
    }

    @Transactional
    @Override
    public List<Notification> notifyClassesCompleted(final List<ClassRecord> classRecords) {
        final Set<List<Long>> invitedPairs = new HashSet<>();
        final List<Notification> created = new ArrayList<>();
        for (final ClassRecord record : classRecords) {
            final boolean firstOfPair = invitedPairs.add(
                    List.of(record.getStudent().getUserId(), record.getTutor().getUserId()));
            if (firstOfPair) {
                created.add(new Notification(record.getStudent(), record.getTutor(),
                        NotificationType.CLASS_COMPLETED_REVIEW, record.getTimeEnd()));
            }
        }
        return createAll(created);
    }

    @Transactional
    @Override
    public Optional<Notification> notifyReviewReceived(final User tutor, final User student) {
        return createOne(new Notification(tutor, student, NotificationType.REVIEW_RECEIVED));
    }

    @Transactional
    @Override
    public Optional<Notification> notifyMadeAdmin(User user) {
        return createOne(new Notification(user, user, NotificationType.MADE_ADMIN));
    }

    @Transactional(readOnly = true)
    @Override
    public Notification getById(final long notificationId) {
        return notificationDao.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(notificationId));
    }

    @Transactional(readOnly = true)
    @Override
    public List<Notification> getRecent(final User user) {
        return notificationDao.findRecentByRecipient(user, NOTIFICATION_DROPDOWN_SIZE);
    }

    @Transactional(readOnly = true)
    @Override
    public int countUnread(final User user) {
        return notificationDao.countUnreadByRecipient(user);
    }

    @Transactional
    @Override
    public Notification open(final long notificationId) {
        final Notification notification = getById(notificationId);
        notificationDao.markRead(notification, OffsetDateTime.now());
        return notification;
    }

    @Transactional
    @Override
    public void markAllAsRead(final User user) {
        final int marked = notificationDao.markAllReadByRecipient(user, OffsetDateTime.now());
        LOGGER.info("Marked {} notification(s) as read for userId={}", marked, user.getUserId());
    }

    @Scheduled(cron = NOTIFICATION_PURGE_SCHEDULE, zone = "UTC")
    @Transactional
    @Override
    public int purgeOld() {
        final int deleted = notificationDao.deleteOlderThan(OffsetDateTime.now().minusDays(NOTIFICATION_RETENTION_DAYS));
        LOGGER.info("Purged {} notification(s) older than {} days", deleted, NOTIFICATION_RETENTION_DAYS);
        return deleted;
    }

    /** A decline of a request nobody had accepted yet reads differently from cancelling an accepted class. */
    private static NotificationType cancelledByTutorType(final ReservationState state) {
        return state == ReservationState.PENDING
                ? NotificationType.RESERVATION_REJECTED
                : NotificationType.RESERVATION_CANCELLED_BY_TUTOR;
    }

    /** Stores it unless its recipient turned its category off. */
    private Optional<Notification> createOne(final Notification notification) {
        return createAll(List.of(notification)).stream().findFirst();
    }

    /** Stores the ones whose recipient wants them (the others are never stored) and returns those. */
    private List<Notification> createAll(final List<Notification> notifications) {
        final List<Notification> wanted = notifications.stream()
                .filter(n -> n.getRecipient().wantsNotification(n.getType().getCategory()))
                .collect(Collectors.toList());
        notificationDao.createAll(wanted);
        if (wanted.size() > 1) {
            LOGGER.info("Created {} notifications", wanted.size());
        }
        return wanted;
    }
}
