package ar.edu.itba.paw.webapp.interceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.NotificationService;

/**
 * Puts what the navbar's bell shows in the model of every rendered page of a
 * signed-in user. {@code postHandle}, not {@code preHandle}, because it
 * writes to the model; and only where there is a page to draw: a redirect, an
 * image or a request with no {@code currentUser} (set by
 * {@code CurrentUserAdvice}, which is the one place that reads the principal)
 * costs no query.
 */
@Component
public class NotificationsInterceptor implements HandlerInterceptor {

    private static final String REDIRECT_PREFIX = "redirect:";

    private final NotificationService notificationService;

    @Autowired
    public NotificationsInterceptor(final NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void postHandle(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final Object handler,
            final ModelAndView modelAndView) {
        if (modelAndView == null
                || modelAndView.getViewName() == null
                || modelAndView.getViewName().startsWith(REDIRECT_PREFIX)
                || !(modelAndView.getModel().get("currentUser") instanceof User)) {
            return;
        }

        final User currentUser = (User) modelAndView.getModel().get("currentUser");
        modelAndView.addObject("notifications", notificationService.getRecent(currentUser));
        modelAndView.addObject("unreadNotificationCount", notificationService.countUnread(currentUser));
    }
}
