package ar.edu.itba.paw.webapp.auth;

import java.io.Serializable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.services.NotificationService;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.TutorService;

/**
 * Centralizes ownership checks used from {@code @PreAuthorize} rules, so
 * neither controllers nor services decide "is this resource mine": e.g.
 * {@code @PreAuthorize("hasPermission(#reservationId, 'reservation', 'student')")}.
 */
@Component
public class PawPermissionEvaluator implements PermissionEvaluator {

    private static final String RESERVATION = "reservation";
    private static final String RECURRING_RESERVATION = "recurringReservation";
    private static final String NOTIFICATION = "notification";
    private static final String USER = "user";
    private static final String TUTOR_PROFILE = "tutorProfile";
    private static final String CERTIFICATE = "certificate";
    private static final String AS_SELF = "self";
    private static final String AS_OWNER = "owner";
    private static final String AS_RECIPIENT = "recipient";
    private static final String AS_STUDENT = "student";
    private static final String AS_TUTOR = "tutor";
    private static final String AS_PARTICIPANT = "participant";

    private final ReservationService reservationService;
    private final ar.edu.itba.paw.services.RecurringReservationService recurringReservationService;
    private final NotificationService notificationService;
    private final TutorService tutorService;

    @Autowired
    public PawPermissionEvaluator(
            final ReservationService reservationService,
            final ar.edu.itba.paw.services.RecurringReservationService recurringReservationService,
            final NotificationService notificationService,
            final TutorService tutorService
    ) {
        this.reservationService = reservationService;
        this.recurringReservationService = recurringReservationService;
        this.notificationService = notificationService;
        this.tutorService = tutorService;
    }

    @Override
    public boolean hasPermission(final Authentication authentication, final Object targetDomainObject,
                                  final Object permission) {
        return false;
    }

    @Override
    public boolean hasPermission(final Authentication authentication, final Serializable targetId,
                                  final String targetType, final Object permission) {
        final Long principalId = principalUserId(authentication);
        if (principalId == null) {
            return false;
        }

        final long id = Long.parseLong(targetId.toString());
        switch (targetType) {
            case RESERVATION:
                return hasReservationPermission(id, principalId, String.valueOf(permission));
            case RECURRING_RESERVATION:
                return hasRecurringReservationPermission(id, principalId, String.valueOf(permission));
            case USER:
                return AS_SELF.equals(String.valueOf(permission)) && id == principalId;
            case TUTOR_PROFILE:
                // A tutor profile's id is its user's id.
                return AS_OWNER.equals(String.valueOf(permission)) && id == principalId;
            case CERTIFICATE:
                // The tutor whose language the certificate backs.
                return AS_OWNER.equals(String.valueOf(permission))
                        && tutorService.getCertifiedLanguage(id).getTutorId() == principalId;
            case NOTIFICATION:
                return AS_RECIPIENT.equals(String.valueOf(permission))
                        && notificationService.getById(id).getRecipient().getUserId() == principalId;
            default:
                return false;
        }
    }

    private boolean hasRecurringReservationPermission(final long recurringReservationId, final long principalId,
                                                      final String permission) {
        final ar.edu.itba.paw.model.RecurringReservation reservation = recurringReservationService.getById(recurringReservationId);
        if (AS_PARTICIPANT.equals(permission)) {
            return reservation.getStudent().getUserId() == principalId || reservation.getTutor().getId() == principalId;
        }
        if (AS_STUDENT.equals(permission)) {
            return reservation.getStudent().getUserId() == principalId;
        }
        if (AS_TUTOR.equals(permission)) {
            return reservation.getTutor().getId() == principalId;
        }
        return false;
    }

    private boolean hasReservationPermission(final long reservationId, final long principalId,
                                              final String permission) {
        final Reservation reservation = reservationService.getById(reservationId);
        if (AS_PARTICIPANT.equals(permission)) {
            return reservation.getStudent().getUserId() == principalId || reservation.getTutor().getId() == principalId;
        }
        if (AS_STUDENT.equals(permission)) {
            return reservation.getStudent().getUserId() == principalId;
        }
        if (AS_TUTOR.equals(permission)) {
            return reservation.getTutor().getId() == principalId;
        }
        return false;
    }
    
    private static Long principalUserId(final Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof PawUserDetails)) {
            return null;
        }
        return ((PawUserDetails) authentication.getPrincipal()).getId();
    }
}
