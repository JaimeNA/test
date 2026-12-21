package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

/** Checks an {@link UploadedFile}: its size and the format its bytes show. */
public class UploadedFileValidator implements ConstraintValidator<UploadedFile, byte[]> {

    private UploadedFile.Kind kind;

    @Override
    public void initialize(final UploadedFile annotation) {
        this.kind = annotation.value();
    }

    @Override
    public boolean isValid(final byte[] bytes, final ConstraintValidatorContext context) {
        if (bytes == null) {
            return true;
        }
        final boolean valid = bytes.length > 0 && bytes.length <= UploadedFile.MAX_BYTES
                && FileFormat.detect(bytes, kind.getFormats()).isPresent();
        if (!valid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(kind.getMessage()).addConstraintViolation();
        }
        return valid;
    }
}
