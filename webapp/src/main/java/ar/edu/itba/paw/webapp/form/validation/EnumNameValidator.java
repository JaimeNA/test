package ar.edu.itba.paw.webapp.form.validation;

import java.util.Arrays;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

/** Checks an {@link EnumName}. */
public class EnumNameValidator implements ConstraintValidator<EnumName, String> {

    private Enum<?>[] values;

    @Override
    public void initialize(final EnumName annotation) {
        this.values = annotation.value().getEnumConstants();
    }

    @Override
    public boolean isValid(final String name, final ConstraintValidatorContext context) {
        return name == null || Arrays.stream(values).anyMatch(value -> value.name().equals(name));
    }
}
