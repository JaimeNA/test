package ar.edu.itba.paw.webapp.interceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import ar.edu.itba.paw.webapp.auth.PawUserDetails;

@Component
public class VerificationInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws Exception {

        Authentication auth =
                SecurityContextHolder.getContext().getAuthentication();

        if (auth != null
                && auth.isAuthenticated()
                && auth.getPrincipal() instanceof PawUserDetails) {

            PawUserDetails authUser =
                    (PawUserDetails) auth.getPrincipal();

            if (authUser.getUser() != null
                    && !authUser.getUser().getEnabled()) {

                response.sendRedirect(
                    request.getContextPath() + "/not-verified"
                );

                return false;
            }
        }

        return true;
    }
}