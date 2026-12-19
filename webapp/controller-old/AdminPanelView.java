package ar.edu.itba.paw.webapp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.services.ReviewReportService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.services.UserService;
import ar.edu.itba.paw.webapp.form.AssignAdminForm;

/** Builds the admin panel view; shared by the GET and the admins POST that fails validation. */
@Component
public class AdminPanelView {

    static final int PAGE_SIZE = 20;

    private final ReviewReportService reviewReportService;
    private final TutorService tutorService;
    private final UserService userService;

    @Autowired
    public AdminPanelView(
            final ReviewReportService reviewReportService,
            final TutorService tutorService,
            final UserService userService) {
        this.reviewReportService = reviewReportService;
        this.tutorService = tutorService;
        this.userService = userService;
    }

    public ModelAndView of(final AdminTab tab, final int page, final AssignAdminForm form) {
        final PageDTO<?> items;
        final String itemsName;
        switch (tab) {
            case CERTIFICATES:
                items = tutorService.findPendingCertificates(page, PAGE_SIZE);
                itemsName = "certificates";
                break;
            case ADMINS:
                items = userService.findAdmins(page, PAGE_SIZE);
                itemsName = "admins";
                break;
            default:
                items = reviewReportService.findReportedReviews(page, PAGE_SIZE);
                itemsName = "reports";
        }
        if (items.isOutOfRange()) {
            return new ModelAndView("redirect:/admin").addObject("tab", tab.getParam());
        }
        return new ModelAndView("admin-panel")
                .addObject("tab", tab)
                .addObject("reportsCount", reviewReportService.countReportedReviews())
                .addObject("certificatesCount", tutorService.countPendingCertificates())
                .addObject(itemsName, items)
                .addObject("assignAdminForm", form);
    }
}
