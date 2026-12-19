package ar.edu.itba.paw.webapp.controller;

import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.NotificationService;

/**
 * The actions of the notification bell. Both change state, hence POST. The
 * bell itself is not rendered here: {@code NotificationsInterceptor} puts its
 * data in the model of every page.
 */
@Controller
public class NotificationController {

    /** The pages "mark all as read" may send the user back to; anything else lands on the home. */
    private static final Set<String> RETURN_PATHS = Set.of("/", "/classes", "/profile");

    private static final String HOME = "/";

    private final NotificationService notificationService;

    @Autowired
    public NotificationController(final NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** Marks the notification as read and takes the user to what it is about. */
    @PostMapping("/notifications/{id:\\d+}/open")
    @PreAuthorize("hasPermission(#id, 'notification', 'recipient')")
    public ModelAndView open(@PathVariable("id") final long id) {
        return NotificationRedirect.to(notificationService.open(id));
    }

    /**
     * Marks every notification of the user as read and goes back to the page
     * the form was on. The page comes from the request, so it is checked
     * against a fixed list instead of being redirected to as given.
     */
    @PostMapping("/notifications/read-all")
    public ModelAndView markAllAsRead(
            @ModelAttribute("currentUser") final User currentUser,
            @RequestParam(value = "returnTo", defaultValue = HOME) final String returnTo
    ) {
        notificationService.markAllAsRead(currentUser);
        return new ModelAndView("redirect:" + (RETURN_PATHS.contains(returnTo) ? returnTo : HOME));
    }
}
