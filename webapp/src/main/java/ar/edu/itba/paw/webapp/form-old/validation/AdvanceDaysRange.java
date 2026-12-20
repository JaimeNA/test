package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/** The minimum advance notice cannot be greater than the maximum advance booking. */
@Documented
@Constraint(validatedBy = AdvanceDaysRangeValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface AdvanceDaysRange {

    String message() default "La anticipación mínima no puede ser mayor a la anticipación máxima.";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
