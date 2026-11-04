package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

import ar.edu.itba.paw.webapp.form.TutorProfileForm;

/**
 * Validates that {@link TutorProfileForm#getMinAdvanceDays()} is less than or
 * equal to {@link TutorProfileForm#getMaxAdvanceDays()}.
 */
public class AdvanceDaysRangeValidator implements ConstraintValidator<AdvanceDaysRange, TutorProfileForm> {

    private static final String MIN_PROPERTY = "minAdvanceDays";
    private static final String MAX_PROPERTY = "maxAdvanceDays";

    @Override
    public boolean isValid(final TutorProfileForm form, final ConstraintValidatorContext context) {
        if (form == null || form.getMinAdvanceDays() == null || form.getMaxAdvanceDays() == null) {
            return true;
        }

        if (form.getMinAdvanceDays() <= form.getMaxAdvanceDays()) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(MIN_PROPERTY)
                .addConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(MAX_PROPERTY)
                .addConstraintViolation();
        return false;
    }
}
