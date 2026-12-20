package ar.edu.itba.paw.services;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.dto.PageDTO;
import ar.edu.itba.paw.model.dto.RatingSummaryDTO;
import ar.edu.itba.paw.model.Review;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.NotificationCategory;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException;
import ar.edu.itba.paw.model.exceptions.ReviewNotFoundException;
import ar.edu.itba.paw.persistence.ReviewDao;

@Service
public class ReviewServiceImpl implements ReviewService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReviewServiceImpl.class);

    private final ReviewDao reviewDao;
    private final ReservationService reservationService;
    private final UserService userService;
    private final EmailService emailService;
    private final NotificationService notificationService;

    @Autowired
    public ReviewServiceImpl(
            final ReviewDao reviewDao,
            @Lazy final ReservationService reservationService,
            final UserService userService,
            final EmailService emailService,
            final NotificationService notificationService
    ) {
        this.reviewDao = reviewDao;
        this.reservationService = reservationService;
        this.userService = userService;
        this.emailService = emailService;
        this.notificationService = notificationService;
    }

    @Transactional
    @Override
    public void saveReview(final long studentId, final long tutorId, final int rating, final String comment) {
        if (!canReview(studentId, tutorId)) {
            throw new ReviewNotAllowedException(studentId, tutorId);
        }

        final Optional<Review> existing = reviewDao.findByTutorAndStudent(tutorId, studentId);
        if (existing.isPresent()) {
            reviewDao.update(existing.get(), rating, comment);
            LOGGER.info("Review updated: tutorId={}, studentId={}", tutorId, studentId);
            return;
        }

        try {
            reviewDao.create(tutorId, studentId, rating, comment);
        } catch (final DuplicateKeyException e) {
            // The UNIQUE(tutor_id, student_id) index is the only source of
            // truth: two concurrent submissions from the same student can
            // both pass the check above; only one of the two inserts.
            throw new ReviewAlreadyExistsException(tutorId, studentId);
        }
        LOGGER.info("Review created: tutorId={}, studentId={}", tutorId, studentId);

        // A tutor id is the id of their user, and TutorService is not available here (it depends on this service).
        final User tutorUser = userService.findById(tutorId).orElseThrow(() -> new UserNotFoundException(tutorId));
        final User student = userService.findById(studentId).orElseThrow(() -> new UserNotFoundException(studentId));

        // Notify the tutor that a review was received
        if (tutorUser.wantsNotification(NotificationCategory.REVIEWS)) {
            emailService.sendReviewReceivedEmail(tutorUser, student, rating, comment);
            notificationService.notifyReviewReceived(tutorUser, student);
        }
    }

    @Transactional(readOnly = true)
    @Override
    public boolean canReview(final long studentId, final long tutorId) {
        return reservationService.hasCompletedClassWith(studentId, tutorId);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<Review> findOwnReview(final long studentId, final long tutorId) {
        return reviewDao.findByTutorAndStudent(tutorId, studentId);
    }

    @Transactional(readOnly = true)
    @Override
    public Review getById(final long reviewId) {
        return reviewDao.findById(reviewId).orElseThrow(() -> new ReviewNotFoundException(reviewId));
    }

    @Transactional(readOnly = true)
    @Override
    public List<Review> findByIds(final Collection<Long> reviewIds) {
        return reviewDao.findByIds(reviewIds);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Review> getReviews(final long tutorId, final int page, final int pageSize) {
        return reviewDao.findByTutor(tutorId, page, pageSize);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Review> getVisibleById(long tutorId, Long viewerId, int page, int pageSize) {
        // If the viewer exists, don't show the reported reviews
        return viewerId == null ? 
            reviewDao.findByTutor(tutorId, page, pageSize) :
            reviewDao.findByTutorNotReportedByUser(tutorId, viewerId, page, pageSize);
    }

    @Transactional(readOnly = true)
    @Override
    public RatingSummaryDTO getSummary(final long tutorId) {
        return getSummaries(List.of(tutorId)).getOrDefault(tutorId, RatingSummaryDTO.EMPTY);
    }

    @Transactional(readOnly = true)
    @Override
    public Map<Long, RatingSummaryDTO> getSummaries(final List<Long> tutorIds) {
        return reviewDao.getSummaries(tutorIds);
    }

    @Override
    @Transactional
    public void deleteReview(final long reviewId) {
        if (!reviewDao.delete(reviewId)) {
            throw new ReviewNotFoundException(reviewId);
        }
        LOGGER.info("Review deleted: reviewId={}", reviewId);
    }
}
