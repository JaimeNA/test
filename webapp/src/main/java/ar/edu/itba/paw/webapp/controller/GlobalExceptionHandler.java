package ar.edu.itba.paw.webapp.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ar.edu.itba.paw.model.exceptions.DuplicateStudentLanguageException;
import ar.edu.itba.paw.model.exceptions.ImageNotFoundException;
import ar.edu.itba.paw.model.exceptions.IncorrectPasswordException;
import ar.edu.itba.paw.model.exceptions.NeighborhoodNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationRejectedException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.UnsupportedImageFormatException;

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

    @ExceptionHandler(ImageNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public void imageNotFound() {
        // 404 with no body: callers requesting a missing image do not need HTML.
    }

    /**
     * The upload size limit is enforced by the MultipartResolver before any
     * validation runs; the form already validates the same with a friendly message.
     */
    @ExceptionHandler({ MaxUploadSizeExceededException.class, UnsupportedImageFormatException.class })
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
     * tab with the error. Flash attribute, not a query param, per CLAUDE.md
     * (never build query strings, and PRG keeps a refresh from re-checking it).
     */
    @ExceptionHandler(IncorrectPasswordException.class)
    public ModelAndView currentPasswordIncorrect(final IncorrectPasswordException e,
                                                  final RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("passwordError", true);
        redirectAttributes.addFlashAttribute("activeTab", "password");
        return new ModelAndView("redirect:/profile");
    }

    @ExceptionHandler(ReservationNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView reservationNotFound() {
        final ModelAndView mav = new ModelAndView("reservation-not-found");
        mav.addObject("errorType", "not_found");
        return mav;
    }
}
