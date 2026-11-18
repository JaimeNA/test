package ar.edu.itba.paw.webapp.controller;

import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Notification;

/**
 * Where opening a notification leads. The type alone decides it (the "by
 * role" types exist for that), so the web never has to ask which side of a
 * class the recipient is on. Navigation belongs to the controller: the
 * service that records a notification does not know HTTP exists.
 */
final class NotificationRedirect {

    private static final String AS_TUTOR = "redirect:/classes?tab=TUTOR";
    private static final String AS_STUDENT = "redirect:/classes?tab=STUDENT";

    /**
     * DOM ids of the contact cards on /classes (built by the list tags from
     * the reservation id): a confirmation lands on the tutor's card, unfolded.
     */
    private static final String RESERVATION_CARD = "counterpart-res-";
    private static final String RECURRING_RESERVATION_CARD = "counterpart-rec-";

    private NotificationRedirect() {
    }

    static ModelAndView to(final Notification notification) {
        return new ModelAndView(switch (notification.getType()) {
            case RESERVATION_REQUESTED,
                 RESERVATION_CANCELLED_BY_STUDENT,
                 RESERVATION_REMINDER_TUTOR,
                 REQUEST_EXPIRED_TUTOR -> AS_TUTOR;
            case RESERVATION_CONFIRMED -> AS_STUDENT + "#" + contactCard(notification);
            case RESERVATION_REJECTED,
                 RESERVATION_CANCELLED_BY_TUTOR,
                 RESERVATION_REMINDER_STUDENT -> AS_STUDENT;
            // The request is gone: the useful next step is finding another tutor.
            case REQUEST_EXPIRED_STUDENT -> "redirect:/";
            case CLASS_COMPLETED_REVIEW -> "redirect:/tutors/" + notification.getActor().getUserId();
            case REVIEW_RECEIVED -> "redirect:/tutors/" + notification.getRecipient().getUserId();
            case MADE_ADMIN -> "redirect:/admin";
        });
    }

    private static String contactCard(final Notification notification) {
        return notification.getRecurringReservationId() != null
                ? RECURRING_RESERVATION_CARD + notification.getRecurringReservationId()
                : RESERVATION_CARD + notification.getReservationId();
    }
}
