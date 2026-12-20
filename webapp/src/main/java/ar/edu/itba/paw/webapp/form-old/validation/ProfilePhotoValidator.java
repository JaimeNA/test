package ar.edu.itba.paw.webapp.form.validation;

import java.io.IOException;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import org.springframework.web.multipart.MultipartFile;

public class ProfilePhotoValidator implements ConstraintValidator<ProfilePhoto, MultipartFile> {

    /** Profile photo size cap, shared with the MultipartResolver. */
    public static final long MAX_BYTES = 5L * 1024 * 1024;

    @Override
    public boolean isValid(final MultipartFile file, final ConstraintValidatorContext context) {
        if (file == null || file.isEmpty()) {
            return true; // the photo is optional
        }
        if (file.getSize() > MAX_BYTES) {
            return false;
        }
        try {
            // The format comes from the bytes, not from the Content-Type the browser declares.
            return FileFormat.detect(file.getBytes(), FileFormat.IMAGES).isPresent();
        } catch (final IOException e) {
            return false;
        }
    }
}
