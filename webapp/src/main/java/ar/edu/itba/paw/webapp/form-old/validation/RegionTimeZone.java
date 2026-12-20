package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * The zone must be one a person can live in: a region id of the tz database
 * ({@code Area/City}), the same list the profile picker offers. A fixed offset
 * or a legacy alias binds to a {@code ZoneId} just fine, which is why the type
 * alone is not enough of a check.
 */
@Target(FIELD)
@Retention(RUNTIME)
@Constraint(validatedBy = RegionTimeZoneValidator.class)
@Documented
public @interface RegionTimeZone {

    String message() default "{constraints.regionTimeZone}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
