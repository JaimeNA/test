package ar.edu.itba.paw.webapp.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.time.ZoneId;
import java.util.Locale;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

import ar.edu.itba.paw.services.UserService;

import ar.edu.itba.paw.webapp.form.AssignAdminForm;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;
import ar.edu.itba.paw.webapp.auth.SessionPrincipalRefresher;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;

@Controller
@PreAuthorize("hasPermission(null, 'user', 'admin')")
public class AdminController {

    private final UserService userService;
    private final SessionPrincipalRefresher sessionPrincipalRefresher;

    @Autowired
    public AdminController(
        final UserService userService,
        final SessionPrincipalRefresher sessionPrincipalRefresher
    ) {
        this.userService = userService;
        this.sessionPrincipalRefresher = sessionPrincipalRefresher;
    }

    @RequestMapping(value = "/admin")
    @PreAuthorize("hasPermission(null, 'admin', 'admin')")
    public ModelAndView adminPanel(@ModelAttribute final AssignAdminForm form) {
        return new ModelAndView("admin-panel").addObject("assignAdminForm", form);
    }

    @RequestMapping(value = "/admin/make-admin", method = RequestMethod.POST)
    public ModelAndView makeAdmin(
            @Valid @ModelAttribute final AssignAdminForm form,
            final BindingResult errors) {
 
        if (errors.hasErrors()) {
            new ModelAndView("admin-panel").addObject("assignAdminForm", form);
        }
 
        try {
            userService.assignRoleByEmail(form.getEmail(), Role.ADMIN);
        } catch (final UserNotFoundException e) {
            errors.rejectValue("email", "adminPanel.makeAdmin.error.userNotFound");
            return new ModelAndView("admin-panel");
        }
 
        return new ModelAndView("redirect:/admin?success=true");
    }

}
