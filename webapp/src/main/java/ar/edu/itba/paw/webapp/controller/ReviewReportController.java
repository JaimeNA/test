package ar.edu.itba.paw.webapp.controller;

import javax.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.services.ReviewService;
import ar.edu.itba.paw.services.ReviewReportService;
import ar.edu.itba.paw.webapp.form.PageForm;

@Controller
@PreAuthorize("hasPermission(null, 'user', 'admin')")
public class ReviewReportController {

    private static final int REVIEW_REPORTS_PAGE_SIZE = 20;

    private final ReviewService reviewService;
    private final ReviewReportService reviewReportService;

    @Autowired
    public ReviewReportController(
            final ReviewService reviewService,
            final ReviewReportService reviewReportService) {
        this.reviewService = reviewService;
        this.reviewReportService = reviewReportService;
    }

    @RequestMapping(value = "/review-reports", method = RequestMethod.GET)
    public ModelAndView list(@Valid @ModelAttribute final PageForm pageForm) {
        final ModelAndView mav = new ModelAndView("review-reports");
        mav.addObject("reports", reviewReportService.findAll(pageForm.getPage(), REVIEW_REPORTS_PAGE_SIZE));
        return mav;
    }

    @RequestMapping(value = "/review-reports/{reviewId:\\d+}/dismiss", method = RequestMethod.POST)
    public ModelAndView dismiss(@PathVariable("reviewId") final long reviewId,
                                final RedirectAttributes redirectAttributes) {
        reviewReportService.deleteByReviewId(reviewId);
        redirectAttributes.addFlashAttribute("reportDismissed", true);
        return new ModelAndView("redirect:/review-reports");
    }
    
    @RequestMapping(value = "/reviews/{reviewId:\\d+}/delete", method = RequestMethod.POST)
    public ModelAndView deleteReview(@PathVariable("reviewId") final long reviewId,
                                     final RedirectAttributes redirectAttributes) {
        reviewService.deleteReview(reviewId);   // cascade removes its reports
        redirectAttributes.addFlashAttribute("reviewDeleted", true);
        return new ModelAndView("redirect:/review-reports");
    }
}
