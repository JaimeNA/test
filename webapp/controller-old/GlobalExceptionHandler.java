package ar.edu.itba.paw.webapp.controller;

import java.io.IOException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.model.exceptions.AlreadyTutorException;
import ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException;
import ar.edu.itba.paw.model.exceptions.DuplicateTutorLanguageException;
import ar.edu.itba.paw.model.exceptions.EmailAlreadyRegisteredException;
import ar.edu.itba.paw.model.exceptions.CertificateLanguageNotOfferedException;
import ar.edu.itba.paw.model.exceptions.CertificateNotFoundException;
import ar.edu.itba.paw.model.exceptions.ImageNotFoundException;
import ar.edu.itba.paw.model.exceptions.InvalidPasswordTokenException;
import ar.edu.itba.paw.model.exceptions.UserAlreadyVerifiedException;
import ar.edu.itba.paw.model.exceptions.UserNotFoundException;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException;
import ar.edu.itba.paw.model.exceptions.NotificationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationRejectedException;
import ar.edu.itba.paw.model.exceptions.FavoriteAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.SelfFavoriteException;
import ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException;
import ar.edu.itba.paw.model.exceptions.TooManyCategoriesException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.InvalidVerificationTokenException;
import ar.edu.itba.paw.model.exceptions.ReviewNotFoundException;
import ar.edu.itba.paw.model.exceptions.TutorLanguageNotFoundException;
import ar.edu.itba.paw.webapp.form.RegisterForm;

/**
 * Maps domain exceptions to HTTP status codes in a single place: no
 * controller decides the status with ifs on what the service returns.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(TutorNotFoundException.class)
    public ModelAndView tutorNotFound() {
        return new ModelAndView("redirect:/404");
    }

    @ExceptionHandler(InvalidVerificationTokenException.class)
    public ModelAndView invalidVerificationToken() {
        ModelAndView mv = new ModelAndView("redirect:/verification-status");
        mv.addObject("verificationSuccessful", false);

        return mv;
    }

    /**
     * Resend pressed on an account that is already verified (e.g. from a page
     * reached with the back button). The session still holds the user as it
     * was before verifying, so log out: the next login reads the verified account.
     */
    @ExceptionHandler(UserAlreadyVerifiedException.class)
    public ModelAndView userAlreadyVerified() {
        return new ModelAndView("redirect:/logout");
    }

    /**
     * /reset-password with an expired, already-used, or forged token: the GET
     * only checks isValidPasswordResetToken before rendering the form, which
     * does not cover the window between GET and POST, nor a direct POST.
     * Send the user back to request a new link instead of a raw 500.
     */
    @ExceptionHandler(InvalidPasswordTokenException.class)
    public ModelAndView invalidPasswordToken(final RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("tokenError", true);
        return new ModelAndView("redirect:/forgot-password");
    }


    @ExceptionHandler(ImageNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public void imageNotFound() {
        // 404 with no body: callers requesting a missing image do not need HTML.
    }

    @ExceptionHandler(ReviewNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public void reviewNotFound() {
        // 404 with no body: callers requesting a missing review do not need HTML.
    }

    @ExceptionHandler(TutorLanguageNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public void tutorLanguaeNotFound() {
        // 404 with no body: callers requesting a missing tutor language do not need HTML.
    }
    /**
     * A certificate the tutor does not have (no file for that language, or a
     * language they do not teach). sendError, not @ResponseStatus on a void
     * handler: only sendError makes the container render the error page
     * web.xml maps to the status; setStatus alone sends an empty body and the
     * browser shows its own page.
     */
    @ExceptionHandler(CertificateNotFoundException.class)
    public void certificateNotFound(final HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    /** A notification that is gone (purged, or never existed): sendError for the same reason as above. */
    @ExceptionHandler(NotificationNotFoundException.class)
    public void notificationNotFound(final HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ModelAndView userNotFound() {
        return new ModelAndView("redirect:/");
    }

    /**
     * Requests the forms never produce, or that a stale tab or a double
     * submit can still send. All are a 400 with the app's own error page (see
     * certificateNotFound for why sendError):
     * <ul>
     *   <li>{@code MaxUploadSizeExceededException}: beyond the MultipartResolver's
     *   limits, which sit well above what the forms validate (see
     *   WebConfig#multipartResolver); a file that is merely too big comes back
     *   as an error on its field instead.</li>
     *   <li>{@code NeighborhoodNotFoundException}: a neighborhood id outside the
     *   catalog; the form only offers real ids.</li>
     *   <li>{@code DuplicateStudentLanguageException},
     *   {@code DuplicateTutorLanguageException}: the same language twice; the
     *   chip pickers only let a language be added once.</li>
     *   <li>{@code TooManyCategoriesException}: more than
     *   {@code TutorCategory.MAX_PER_TUTOR}; the picker and the form cap them.</li>
     *   <li>{@code CertificateLanguageNotOfferedException}: a certificate for a
     *   language the publication does not offer; the form only posts the
     *   files of the selected languages.</li>
     *   <li>{@code ReviewNotAllowedException}: a review from a student who never
     *   had a completed class with the tutor; the form only renders when
     *   {@code canReview} is true, so tampering or a stale tab.</li>
     *   <li>{@code ReviewAlreadyExistsException}: two near-simultaneous first
     *   reviews; UNIQUE(tutor_id, student_id) lets only one insert through.</li>
     *   <li>{@code SelfFavoriteException}: a tutor favoriting their own profile;
     *   tutor-detail.jsp does not render the star on one's own page.</li>
     *   <li>{@code ReservationAlreadyPastException}: a cancel on a class that
     *   already happened; classesList.tag does not render the button for it.</li>
     * </ul>
     */
    @ExceptionHandler({
            MaxUploadSizeExceededException.class,
            NeighborhoodNotFoundException.class,
            DuplicateStudentLanguageException.class,
            DuplicateTutorLanguageException.class,
            TooManyCategoriesException.class,
            CertificateLanguageNotOfferedException.class,
            ReviewNotAllowedException.class,
            ReviewAlreadyExistsException.class,
            SelfFavoriteException.class,
            ReservationAlreadyPastException.class,
            ar.edu.itba.paw.model.exceptions.InvalidAdvanceDaysException.class })
    public void badRequest(final HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_BAD_REQUEST);
    }

    /**
     * Two near-simultaneous favorites of the same tutor (a double click): the
     * other one already did it, so the student just lands on the tutor page.
     */
    @ExceptionHandler(FavoriteAlreadyExistsException.class)
    public ModelAndView favoriteAlreadyExists(final FavoriteAlreadyExistsException e) {
        return new ModelAndView("redirect:/tutors/" + e.getTutorId());
    }

    /**
     * A booking the domain refused: the student goes back to the tutor page,
     * which shows the reason the exception carries. The redirect keeps the
     * failed POST out of the history, so a refresh does not retry it.
     */
    @ExceptionHandler(ReservationRejectedException.class)
    public ModelAndView reservationRejected(final ReservationRejectedException e,
                                            final RedirectAttributes redirectAttributes) {
        return ReservationRedirect.rejected(e.getTutorId(), e.getRejection(), redirectAttributes);
    }

    /**
     * The current password given in {@code /profile/password} did not match:
     * the student goes back to the account page, which shows the password
     * tab with the error. Flash attribute, not a query param, per AGENTS.md
     * (never build query strings, and PRG keeps a refresh from re-checking it).
     */
    @ExceptionHandler(IncorrectPasswordException.class)
    public ModelAndView currentPasswordIncorrect(final IncorrectPasswordException e,
                                                  final RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("passwordError", true);
        redirectAttributes.addFlashAttribute("activeTab", "password");
        return new ModelAndView("redirect:/profile");
    }

    /**
     * The email was free when the register form loaded but taken by the time
     * the POST landed (race, or a resubmit): re-show the register form with
     * the field flagged, same as any other validation error on that form.
     *
     * <p>Unlike a normal {@code @RequestMapping}, an {@code @ExceptionHandler}
     * method cannot take a data-bound {@code @ModelAttribute} parameter —
     * Spring's {@code ExceptionHandlerExceptionResolver} has no resolver for
     * it and the invocation fails with "No suitable resolver", silently
     * falling back to the original uncaught exception (a 500). The request's
     * own parameters are still there, so the form is rebuilt from those by
     * hand instead, and the {@link BindingResult} is registered under the
     * key {@code <form:form>}/{@code <form:errors>} expect.</p>
     */
    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ModelAndView emailAlreadyRegistered(final HttpServletRequest request) {
        final RegisterForm form = new RegisterForm();
        form.setName(request.getParameter("name"));
        form.setEmail(request.getParameter("email"));

        final Errors errors = new BeanPropertyBindingResult(form, "registerForm");
        errors.rejectValue("email", "register.email.alreadyRegistered");

        return UserController.registerView()
                .addObject("registerForm", form)
                .addObject(BindingResult.MODEL_KEY_PREFIX + "registerForm", errors);
    }

    /**
     * A publish for a user who already has a tutor profile: the stale navbar
     * link ("Become a tutor") can still route an existing tutor
     * here within the same session (see refreshSessionPrincipal in
     * TutorController), so this is reachable, not just tampering. Send them
     * to the edit page for the profile they already have.
     */
    @ExceptionHandler(AlreadyTutorException.class)
    public ModelAndView alreadyTutor() {
        return new ModelAndView("redirect:/tutor/profile/edit");
    }

    @ExceptionHandler(ReservationNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView reservationNotFound() {
        final ModelAndView mav = new ModelAndView("reservation-not-found");
        mav.addObject("errorType", "not_found");
        return mav;
    }
}
