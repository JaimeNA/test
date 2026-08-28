package ar.edu.itba.paw.webapp.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

import ar.edu.itba.paw.model.exceptions.ImageNotFoundException;
import ar.edu.itba.paw.model.exceptions.TutorNotFoundException;
import ar.edu.itba.paw.model.exceptions.UnsupportedImageFormatException;

/**
 * Traduce las excepciones de dominio a status HTTP en un solo lugar: ningun
 * controller decide el status con ifs sobre lo que devuelve el service.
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
        // 404 sin cuerpo: quien pide una imagen inexistente no necesita HTML.
    }

    /**
     * El tope de subida lo corta el MultipartResolver antes de que corra
     * ninguna validacion; el form ya valida lo mismo con un mensaje amable.
     */
    @ExceptionHandler({ MaxUploadSizeExceededException.class, UnsupportedImageFormatException.class })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalidUpload() {
    }
}
