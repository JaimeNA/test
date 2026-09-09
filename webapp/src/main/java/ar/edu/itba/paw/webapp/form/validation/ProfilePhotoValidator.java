package ar.edu.itba.paw.webapp.form.validation;

import java.io.IOException;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.model.ImageFormat;

public class ProfilePhotoValidator implements ConstraintValidator<ProfilePhoto, MultipartFile> {

    /** Tope de la foto de perfil, compartido con el MultipartResolver. */
    public static final long MAX_BYTES = 5L * 1024 * 1024;

    @Override
    public boolean isValid(final MultipartFile file, final ConstraintValidatorContext context) {
        if (file == null || file.isEmpty()) {
            return true; // la foto es opcional
        }
        if (file.getSize() > MAX_BYTES) {
            return false;
        }
        try {
            // El formato sale de los bytes, no del Content-Type que declara el browser.
            return ImageFormat.detect(file.getBytes()).isPresent();
        } catch (final IOException e) {
            return false;
        }
    }
}
