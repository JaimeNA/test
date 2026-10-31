package ar.edu.itba.paw.webapp.controller;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.dto.BookingCalendarDTO;
import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.Review;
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

    /** The weekly recurring hours already taken on those same days. */
    static final String RECURRING_BOOKED_ATTRIBUTE = "recurringBooked";

    /** The weekly recurring hours that have started on or before those days. */
    static final String EFFECTIVE_RECURRING_BOOKED_ATTRIBUTE = "effectiveRecurringBooked";

    /** Model attribute the review form on the page binds to. */
    static final String REVIEW_FORM_ATTRIBUTE = "reviewForm";

    /** The tutor's reviews, most recently edited first. */
    static final String REVIEWS_ATTRIBUTE = "reviews";

    /** Whether the viewer is a student who can leave (or edit) a review for this tutor. */
    static final String CAN_REVIEW_ATTRIBUTE = "canReview";

    /** Whether the viewer marked this tutor as favorite (never true on one's own page). */
    static final String FAVORITE_ATTRIBUTE = "favorite";

    /** Small on purpose: the page shows the section, not a browsing experience of it. */
    private static final int REVIEWS_PAGE_SIZE = 3;

    private static final String VIEW_NAME = "tutor-detail";

    private final ReservationService reservationService;
    private final ReviewService reviewService;
    private final TutorService tutorService;

    @Autowired
    TutorDetailView(final ReservationService reservationService, final ReviewService reviewService,
                    final TutorService tutorService) {
        this.reservationService = reservationService;
        this.reviewService = reviewService;
        this.tutorService = tutorService;
    }

    /** The GET: the review form (if any) is loaded fresh, prefilled from the viewer's own review. */
    ModelAndView of(final long tutorId, final ZoneId viewerZone, final User viewer, final int reviewPage) {
        return of(tutorId, viewerZone, viewer, reviewPage, null, null);
    }

    ModelAndView of(final long tutorId, final ZoneId viewerZone, final User viewer, final int reviewPage,
                    final LocalDate requestedWeek) {
        return of(tutorId, viewerZone, viewer, reviewPage, null, requestedWeek);
    }

    ModelAndView of(final long tutorId, final ZoneId viewerZone, final User viewer, final int reviewPage,
                    final ReviewForm boundForm) {
        return of(tutorId, viewerZone, viewer, reviewPage, boundForm, null);
    }

    /**
     * A booking or review submit that failed validation reaches this
     * overload with the form Spring already bound the failed request onto
     * ({@code boundForm}), so the student's typed rating/comment and the
     * field errors survive the re-render instead of being overwritten by a
     * freshly loaded one.
     */
    ModelAndView of(final long tutorId, final ZoneId viewerZone, final User viewer, final int reviewPage,
                    final ReviewForm boundForm, final java.time.LocalDate requestedWeek) {
        final Long viewerId = viewer == null ? null : viewer.getUserId();
        final BookingCalendarDTO calendar = reservationService.getBookingCalendar(tutorId, viewerId, viewerZone, requestedWeek);

        final boolean canReview = viewer != null && reviewService.canReview(viewer.getUserId(), tutorId);

        final ReviewForm reviewForm = boundForm != null ? boundForm : ownReviewForm(viewer, tutorId);

        final boolean favorite = viewer != null && viewer.getUserId() != tutorId
                && tutorService.isFavorite(viewer, calendar.getTutor());

        // If the user is logged in, don't show the reported reviews
        final PageDTO<Review> reviews = viewer == null ? 
            reviewService.getReviews(tutorId, reviewPage, REVIEWS_PAGE_SIZE) :
            reviewService.getReviewsNotReportedByUser(tutorId, viewerId, reviewPage, REVIEWS_PAGE_SIZE);

        final LocalDate today = LocalDate.now(viewerZone);
        final LocalDate minBookingDate = today.plusDays(calendar.getTutor().getMinAdvanceDays());

        return new ModelAndView(VIEW_NAME)
                .addObject("tutor", calendar.getTutor())
                .addObject("today", today)
                .addObject("minBookingDate", minBookingDate)
                .addObject(FAVORITE_ATTRIBUTE, favorite)
                .addObject("calendar", calendar)
                .addObject(AVAILABILITY_ATTRIBUTE, calendar.getAvailability())
                .addObject(BOOKED_ATTRIBUTE, calendar.getBooked())
                .addObject(RECURRING_BOOKED_ATTRIBUTE, calendar.getRecurringBooked())
                .addObject(EFFECTIVE_RECURRING_BOOKED_ATTRIBUTE, calendar.getEffectiveRecurringBooked())
                .addObject("currentWeek", calendar.getCurrentWeek())
                .addObject("prevWeek", calendar.getPrevWeek())
                .addObject("nextWeek", calendar.getNextWeek())
                .addObject("hasPrevWeek", calendar.hasPrevWeek())
                .addObject("hasNextWeek", calendar.hasNextWeek())
                .addObject(REVIEWS_ATTRIBUTE, reviews)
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
