package ar.edu.itba.paw.webapp.form.validation;

import java.lang.reflect.Field;
import java.util.Objects;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

public class FieldMatchValidator implements ConstraintValidator<FieldMatch, Object> {
    private String firstFieldName;
    private String secondFieldName;

    @Override
    public void initialize(final FieldMatch constraintAnnotation) {
        firstFieldName = constraintAnnotation.first();
        secondFieldName = constraintAnnotation.second();
    }

    @Override
    public boolean isValid(final Object value, final ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        final Object firstObj = getFieldValue(value, firstFieldName);
        final Object secondObj = getFieldValue(value, secondFieldName);

        final boolean isValid = Objects.equals(firstObj, secondObj);

        if (!isValid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode(secondFieldName)
                    .addConstraintViolation();
        }

        return isValid;
    }

    private static Object getFieldValue(final Object target, final String fieldName) {
        Class<?> current = target.getClass();
        while (current != null && current != Object.class) {
            try {
                final Field field = current.getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.get(target);
            } catch (final NoSuchFieldException e) {
                current = current.getSuperclass();
            } catch (final IllegalAccessException e) {
                throw new IllegalStateException(
                        String.format("FieldMatchValidator could not access field '%s' on class %s",
                                fieldName, target.getClass().getName()), e);
            }
        }
        throw new IllegalStateException(
                String.format("FieldMatchValidator could not find field '%s' on class %s",
                        fieldName, target.getClass().getName()));
    }
}