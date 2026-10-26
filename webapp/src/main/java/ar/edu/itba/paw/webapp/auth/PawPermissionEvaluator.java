package ar.edu.itba.paw.webapp.auth;

import java.io.Serializable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.Reservation;
import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.services.NotificationService;
import ar.edu.itba.paw.services.ReservationService;

/**
 * Centralizes ownership checks used from {@code @PreAuthorize} rules, so
 * neither controllers nor services decide "is this resource mine": e.g.
 * {@code @PreAuthorize("hasPermission(#reservationId, 'reservation', 'student')")}.
 *
 * <p>{@code targetType} "tutorProfile" needs no lookup: in this schema a
 * tutor profile's id IS the owning user's id.</p>
 */
@Component
public class PawPermissionEvaluator implements PermissionEvaluator {

    private static final String RESERVATION = "reservation";
    private static final String RECURRING_RESERVATION = "recurringReservation";
    private static final String TUTOR_PROFILE = "tutorProfile";
    private static final String NOTIFICATION = "notification";
    private static final String AS_RECIPIENT = "recipient";
    private static final String AS_STUDENT = "student";
    private static final String AS_TUTOR = "tutor";
    private static final String AS_ADMIN = "admin";

    private final ReservationService reservationService;
    private final ar.edu.itba.paw.services.RecurringReservationService recurringReservationService;
    private final NotificationService notificationService;

    @Autowired
    public PawPermissionEvaluator(
            final ReservationService reservationService,
            final ar.edu.itba.paw.services.RecurringReservationService recurringReservationService,
            final NotificationService notificationService
    ) {
        this.reservationService = reservationService;
        this.recurringReservationService = recurringReservationService;
        this.notificationService = notificationService;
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
        
        if (AS_ADMIN.equals(String.valueOf(permission))) {
            return !NOTIFICATION.equals(targetType) && isAdmin(authentication);
        }

        final long id = Long.parseLong(targetId.toString());
        switch (targetType) {
            case RESERVATION:
                return hasReservationPermission(id, principalId, String.valueOf(permission));
            case RECURRING_RESERVATION:
                return hasRecurringReservationPermission(id, principalId, String.valueOf(permission));
            case NOTIFICATION:
                return AS_RECIPIENT.equals(String.valueOf(permission))
                        && notificationService.getById(id).getRecipient().getUserId() == principalId;
            case TUTOR_PROFILE:
                return id == principalId;
                
            default:
                return false;
        }
    }

    private boolean hasRecurringReservationPermission(final long recurringReservationId, final long principalId,
                                                      final String permission) {
        final ar.edu.itba.paw.model.RecurringReservation reservation = recurringReservationService.getById(recurringReservationId);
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
        if (AS_STUDENT.equals(permission)) {
            return reservation.getStudent().getUserId() == principalId;
        }
        if (AS_TUTOR.equals(permission)) {
            return reservation.getTutor().getId() == principalId;
        }
        return false;
    }

    private static boolean isAdmin(final Authentication authentication) {
        // Safe cast: principalUserId() already rejected non-PawUserDetails principals.
        return ((PawUserDetails) authentication.getPrincipal()).getUser().getRoles().contains(Role.ADMIN);
    }

    private static Long principalUserId(final Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof PawUserDetails)) {
            return null;
        }
        return ((PawUserDetails) authentication.getPrincipal()).getUser().getUserId();
    }
}
