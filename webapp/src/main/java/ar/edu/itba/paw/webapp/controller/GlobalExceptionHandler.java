package ar.edu.itba.paw.webapp.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.exceptions.ImageNotFoundException;
import ar.edu.itba.paw.model.exceptions.ReservationNotFoundException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.UnsupportedImageFormatException;

/**
 * Maps domain exceptions to HTTP status codes in a single place: no
 * controller decides the status with ifs on what the service returns.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(TutorNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView tutorNotFound() {
        return new ModelAndView("not-found");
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

    @ExceptionHandler(ReservationNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView reservationNotFound() {
        final ModelAndView mav = new ModelAndView("reservation-not-found");
        mav.addObject("errorType", "not_found");
        return mav;
    }
}
