package ar.edu.itba.paw.webapp.controller;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.RequestContextUtils;

import ar.edu.itba.paw.model.exceptions.CertificateChangedException;
import ar.edu.itba.paw.model.exceptions.CertificateNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReviewNotFoundException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotFoundException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.services.ReviewReportService;
import ar.edu.itba.paw.services.ReviewService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.form.AssignAdminForm;
import ar.edu.itba.paw.webapp.form.PageForm;

/** Access is by URL rule in WebAuthConfig: {@code /admin/**} requires the admin role. */
@Controller
public class AdminController {

    private static final String MESSAGE = "adminMessage";

    private final AdminPanelView adminPanelView;
    private final ReviewService reviewService;
    private final ReviewReportService reviewReportService;
    private final TutorService tutorService;
    private final UserService userService;

    @Autowired
    public AdminController(
            final AdminPanelView adminPanelView,
            final ReviewService reviewService,
            final ReviewReportService reviewReportService,
            final TutorService tutorService,
            final UserService userService) {
        this.adminPanelView = adminPanelView;
        this.reviewService = reviewService;
        this.reviewReportService = reviewReportService;
        this.tutorService = tutorService;
        this.userService = userService;
    }

    @RequestMapping(value = "/admin", method = RequestMethod.GET)
    public ModelAndView panel(
            @RequestParam(value = "tab", defaultValue = "reports") final AdminTab tab,
            @Valid @ModelAttribute final PageForm pageForm,
            @ModelAttribute final AssignAdminForm form) {
        return adminPanelView.of(tab, pageForm.getPage(), form);
    }

    @RequestMapping(value = "/admin/reports/{reviewId:\\d+}/dismiss", method = RequestMethod.POST)
    public ModelAndView dismissReport(
            @PathVariable("reviewId") final long reviewId,
            @RequestParam(value = "page", defaultValue = "1") final int page,
            final RedirectAttributes redirectAttributes) {
        reviewReportService.dismiss(reviewService.getById(reviewId));
        return done(AdminTab.REPORTS, page, "reportDismissed", redirectAttributes);
    }

    @RequestMapping(value = "/admin/reviews/{reviewId:\\d+}/delete", method = RequestMethod.POST)
    public ModelAndView deleteReview(
            @PathVariable("reviewId") final long reviewId,
            @RequestParam(value = "page", defaultValue = "1") final int page,
            final RedirectAttributes redirectAttributes) {
        reviewService.deleteReview(reviewService.getById(reviewId));
        return done(AdminTab.REPORTS, page, "reviewDeleted", redirectAttributes);
    }

    @RequestMapping(value = "/admin/certificates/{tutorLanguageId:\\d+}/verify", method = RequestMethod.POST)
    public ModelAndView verifyCertificate(
            @PathVariable("tutorLanguageId") final long tutorLanguageId,
            @RequestParam("certificateId") final long certificateId,
            @RequestParam(value = "page", defaultValue = "1") final int page,
            final RedirectAttributes redirectAttributes) {
        tutorService.verifyCertificate(tutorService.getLanguageById(tutorLanguageId), certificateId);
        return done(AdminTab.CERTIFICATES, page, "certificateVerified", redirectAttributes);
    }

    @RequestMapping(value = "/admin/certificates/{tutorLanguageId:\\d+}/reject", method = RequestMethod.POST)
    public ModelAndView rejectCertificate(
            @PathVariable("tutorLanguageId") final long tutorLanguageId,
            @RequestParam("certificateId") final long certificateId,
            @RequestParam(value = "page", defaultValue = "1") final int page,
            final RedirectAttributes redirectAttributes) {
        tutorService.rejectCertificate(tutorService.getLanguageById(tutorLanguageId), certificateId);
        return done(AdminTab.CERTIFICATES, page, "certificateRejected", redirectAttributes);
    }

    @RequestMapping(value = "/admin/admins", method = RequestMethod.POST)
    public ModelAndView makeAdmin(
            @Valid @ModelAttribute final AssignAdminForm form,
            final BindingResult errors,
            final RedirectAttributes redirectAttributes) {
        if (errors.hasErrors()) {
            return adminPanelView.of(AdminTab.ADMINS, 1, form);
        }
        try {
            userService.makeAdmin(form.getEmail());
        } catch (final UserNotFoundException e) {
            errors.rejectValue("email", "adminPanel.makeAdmin.error.userNotFound");
            return adminPanelView.of(AdminTab.ADMINS, 1, form);
        }
        return done(AdminTab.ADMINS, 1, "adminAdded", redirectAttributes);
    }

    /**
     * The review, language or certificate is gone or changed since the page
     * was drawn (a double click, or another admin got there first): back to
     * the panel, same message for all four.
     */
    @ExceptionHandler({
            ReviewNotFoundException.class,
            TutorLanguageNotFoundException.class,
            CertificateNotFoundException.class,
            CertificateChangedException.class })
    public ModelAndView stale(final HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put(MESSAGE, "stale");
        final AdminTab tab = request.getRequestURI().contains("/admin/certificates/")
                ? AdminTab.CERTIFICATES : AdminTab.REPORTS;
        return new ModelAndView("redirect:/admin").addObject("tab", tab.getParam());
    }

    private static ModelAndView done(final AdminTab tab, final int page, final String message,
                                     final RedirectAttributes redirectAttributes) {
        redirectAttributes.addAttribute("tab", tab.getParam());
        redirectAttributes.addAttribute("page", page);
        redirectAttributes.addFlashAttribute(MESSAGE, message);
        return new ModelAndView("redirect:/admin");
    }
}
