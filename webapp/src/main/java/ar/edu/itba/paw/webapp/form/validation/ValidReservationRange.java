package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/**
 * A range of the reservation listing: each end is optional, and with both, {@code to} comes after
 * {@code from}. Reported on {@code to}, the parameter to change.
 */
@Documented
@Constraint(validatedBy = ValidReservationRangeValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidReservationRange {

    String message() default "{api.validation.range.order}";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
