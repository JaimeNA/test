package ar.edu.itba.paw.webapp.form.validation;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;
import java.lang.reflect.Field;
import java.time.OffsetDateTime;
import java.time.Duration;

public class MaxTimeValidator implements ConstraintValidator<MaxTime, Object> {

    private String startFieldName;
    private String endFieldName;
    private long maxHours;

    @Override
    public void initialize(final MaxTime constraintAnnotation) {
        startFieldName = constraintAnnotation.start();
        endFieldName = constraintAnnotation.end();
        maxHours = constraintAnnotation.maxHours();
    }

    @Override
    public boolean isValid(final Object value, final ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        try {
            final Field startField = value.getClass().getDeclaredField(startFieldName);
            startField.setAccessible(true);
            final Object startObj = startField.get(value);

            final Field endField = value.getClass().getDeclaredField(endFieldName);
            endField.setAccessible(true);
            final Object endObj = endField.get(value);

            // Let other validators handle @NotNull, etc.
            if (startObj == null || endObj == null) {
                return true;
            }

            if (!(startObj instanceof OffsetDateTime)
                    || !(endObj instanceof OffsetDateTime)) {
                return true;
            }

            final OffsetDateTime start = (OffsetDateTime) startObj;
            final OffsetDateTime end = (OffsetDateTime) endObj;

            final Duration duration = Duration.between(start, end);

            final boolean isValid =
                    !duration.isNegative()
                    && duration.toHours() <= maxHours;

            if (!isValid) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(
                                context.getDefaultConstraintMessageTemplate())
                        .addPropertyNode(endFieldName)
                        .addConstraintViolation();
            }

            return isValid;
        } catch (NoSuchFieldException | IllegalAccessException e) {
            return true;
        }
    }
}
