package ar.edu.itba.paw.webapp.form.validation;

import java.time.DateTimeException;
import java.time.OffsetDateTime;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

/** Checks {@link IsoOffsetDateTime}: parsing is what rejects a date that does not exist, as {@code 2026-02-30}. */
public class IsoOffsetDateTimeValidator implements ConstraintValidator<IsoOffsetDateTime, String> {

    @Override
    public boolean isValid(final String value, final ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        try {
            OffsetDateTime.parse(value);
            return true;
        } catch (final DateTimeException e) {
            return false;
        }
    }
}
