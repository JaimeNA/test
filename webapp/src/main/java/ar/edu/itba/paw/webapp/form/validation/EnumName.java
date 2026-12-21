package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/**
 * The text, if any came, is the name of one of the values of {@link #value}. For a multipart
 * part, which Jersey cannot convert to an enum without failing the whole request with a 500.
 */
@Documented
@Constraint(validatedBy = EnumNameValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface EnumName {

    Class<? extends Enum<?>> value();

    String message() default "{api.validation.enumName}";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
