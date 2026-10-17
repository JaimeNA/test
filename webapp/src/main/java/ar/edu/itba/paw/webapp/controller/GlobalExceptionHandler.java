package ar.edu.itba.paw.webapp.controller;

import javax.servlet.http.HttpServletRequest;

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
import ar.edu.itba.paw.model.exceptions.ReservationAlreadyPastException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationRejectedException;
import ar.edu.itba.paw.model.exceptions.ReviewAlreadyExistsException;
import ar.edu.itba.paw.model.exceptions.ReviewNotAllowedException;
import ar.edu.itba.paw.model.exceptions.TooManyCategoriesException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.InvalidVerificationTokenException;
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

    /** A missing certificate is a 404, shown by the container's error page (web.xml). */
    @ExceptionHandler(CertificateNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public void certificateNotFound() {
    }

    /**
     * A certificate for a language the publication does not offer: the form
     * only posts the files of the selected languages, so this is a tampered
     * request, same category as duplicateTutorLanguage below.
     */
    @ExceptionHandler(CertificateLanguageNotOfferedException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void certificateLanguageNotOffered() {
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ModelAndView userNotFound() {
        return new ModelAndView("redirect:/");
    }

    /**
     * A request beyond the MultipartResolver's limits, which sit well above
     * what the forms validate (see WebConfig#multipartResolver): a file that is
     * merely too big comes back as an error on its field instead. Reaching this
     * takes a request no form produces, so a plain 400 is enough.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalidUpload() {
    }

    /**
     * A publish that named a neighborhood id outside the catalog: the form
     * only offers real ids, so this is a tampered request, not a user mistake.
     */
    @ExceptionHandler(NeighborhoodNotFoundException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void neighborhoodNotFound() {
    }

    /**
     * A profile edit that listed the same learning language twice: the chip
     * picker only lets you add a language once, so this means tampering,
     * same category as neighborhoodNotFound above.
     */
    @ExceptionHandler(DuplicateStudentLanguageException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void duplicateStudentLanguage(final DuplicateStudentLanguageException e) {
    }

    /**
     * A tutor publish/edit that listed the same taught language twice: the
     * chip picker only lets a language be added once, same tampering
     * category as duplicateStudentLanguage above.
     */
    @ExceptionHandler(DuplicateTutorLanguageException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void duplicateTutorLanguage(final DuplicateTutorLanguageException e) {
    }

    /**
     * A tutor publish/edit that chose more categories than
     * {@code TutorCategory.MAX_PER_TUTOR}. The picker disables the rest at the
     * limit and the form caps them too, so this is only reached by a caller
     * that skipped both: same tampering category as duplicateTutorLanguage.
     */
    @ExceptionHandler(TooManyCategoriesException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void tooManyCategories(final TooManyCategoriesException e) {
    }

    /**
     * A submit for a student who never had a completed class with this
     * tutor: the form only renders when {@code canReview} is true, so this
     * means either tampering or a stale tab left open past that point.
     */
    @ExceptionHandler(ReviewNotAllowedException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void reviewNotAllowed(final ReviewNotAllowedException e) {
    }

    /**
     * Two near-simultaneous submits of the same student's first review on a
     * tutor: the UNIQUE(tutor_id, student_id) index lets only one insert
     * through, the other lands here instead of a raw 500.
     */
    @ExceptionHandler(ReviewAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void reviewAlreadyExists(final ReviewAlreadyExistsException e) {
    }

    /**
     * A cancel on a class whose time already passed: the cancel buttons in
     * classesList.tag do not render for a past class, so this too is
     * tampering or a stale tab.
     */
    @ExceptionHandler(ReservationAlreadyPastException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void reservationAlreadyPast(final ReservationAlreadyPastException e) {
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
