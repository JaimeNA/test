package ar.edu.itba.paw.webapp.controller;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.NotificationService;

/**
 * Puts what the navbar's bell shows in the model of every page of a signed-in
 * user. Reads {@code currentUser} from the model (set by
 * {@link CurrentUserAdvice}, the only place that reads the principal), so it
 * must run after it.
 */
@ControllerAdvice
// Without @Order, the relative order of two @ControllerAdvice beans is undefined, so currentUser might not be in the model yet.
@Order(Ordered.LOWEST_PRECEDENCE)
public class NotificationsAdvice {

    private final NotificationService notificationService;

    public NotificationsAdvice(final NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute
    public void notifications(final Model model) {
        if (!(model.asMap().get("currentUser") instanceof User)) {
            return;
        }
        final User currentUser = (User) model.asMap().get("currentUser");
        model.addAttribute("notifications", notificationService.getRecent(currentUser));
        model.addAttribute("unreadNotificationCount", notificationService.countUnread(currentUser));
    }
}