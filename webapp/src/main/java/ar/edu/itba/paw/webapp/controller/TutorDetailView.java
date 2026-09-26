package ar.edu.itba.paw.webapp.controller;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.Tutor;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.ReviewService;
import ar.edu.itba.paw.services.TutorService;
import ar.edu.itba.paw.webapp.form.ReviewForm;

/**
 * The tutor page. Three handlers render it — the GET, a booking whose form
 * did not validate, and a review whose form did not validate — so what the
 * view needs is assembled here once instead of on every side.
 */
@Component
class TutorDetailView {

    /** Model attribute the booking form on the page binds to. */
    static final String RESERVATION_FORM_ATTRIBUTE = "reservationForm";

    /** The tutor's agenda, projected onto the days the page shows, in the viewer's zone. */
    static final String AVAILABILITY_ATTRIBUTE = "availability";

    /** The hours already taken on those same days, in the viewer's zone. */
    static final String BOOKED_ATTRIBUTE = "booked";

    /** Model attribute the review form on the page binds to. */
    static final String REVIEW_FORM_ATTRIBUTE = "reviewForm";

    /** The tutor's reviews, most recently edited first. */
    static final String REVIEWS_ATTRIBUTE = "reviews";

    /** Whether the viewer is a student who can leave (or edit) a review for this tutor. */
    static final String CAN_REVIEW_ATTRIBUTE = "canReview";

    /** Small on purpose: the page shows the section, not a browsing experience of it. */
    private static final int REVIEWS_PAGE_SIZE = 5;

    private static final String VIEW_NAME = "tutor-detail";

    private final TutorService tutorService;
    private final ReservationService reservationService;
    private final ReviewService reviewService;

    @Autowired
    TutorDetailView(final TutorService tutorService, final ReservationService reservationService,
                    final ReviewService reviewService) {
        this.tutorService = tutorService;
        this.reservationService = reservationService;
        this.reviewService = reviewService;
    }

    /** The GET: the review form (if any) is loaded fresh, prefilled from the viewer's own review. */
    ModelAndView of(final long tutorId, final ZoneId viewerZone, final User viewer, final int reviewPage) {
        return of(tutorId, viewerZone, viewer, reviewPage, null);
    }

    /**
     * A booking or review submit that failed validation reaches this
     * overload with the form Spring already bound the failed request onto
     * ({@code boundForm}), so the student's typed rating/comment and the
     * field errors survive the re-render instead of being overwritten by a
     * freshly loaded one.
     *
     * Both grids are drawn on the viewer's clock, for the seven days that
     * start tomorrow (the viewer's tomorrow): nothing of today is offered, so
     * a block on the page is never one that has already gone by.
     */
    ModelAndView of(final long tutorId, final ZoneId viewerZone, final User viewer, final int reviewPage,
                    final ReviewForm boundForm) {
        final Tutor tutor = tutorService.getPublishedById(tutorId);
        final LocalDate firstDay = LocalDate.now(viewerZone).plusDays(1);
        final int safeReviewPage = Math.max(reviewPage, 1);

        final boolean canReview = viewer != null
                && reservationService.hasCompletedClassWith(viewer.getUserId(), tutorId);

        final ReviewForm reviewForm = boundForm != null ? boundForm : ownReviewForm(viewer, tutorId);

        return new ModelAndView(VIEW_NAME)
                .addObject("tutor", tutor)
                .addObject(AVAILABILITY_ATTRIBUTE, tutor.agendaFor(viewerZone, firstDay))
                .addObject(BOOKED_ATTRIBUTE, reservationService.getBookedGrid(tutorId, viewerZone, firstDay))
                .addObject(REVIEWS_ATTRIBUTE, reviewService.getReviews(tutorId, safeReviewPage, REVIEWS_PAGE_SIZE))
                .addObject(CAN_REVIEW_ATTRIBUTE, canReview)
                .addObject(REVIEW_FORM_ATTRIBUTE, reviewForm);
    }

    private ReviewForm ownReviewForm(final User viewer, final long tutorId) {
        if (viewer == null) {
            return new ReviewForm();
        }
        return reviewService.findOwnReview(viewer.getUserId(), tutorId)
                .map(ReviewForm::of)
                .orElseGet(ReviewForm::new);
    }
}
