package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * A booking may not span more than {@link #hours()} of the grid. The
 * violation is reported on the end block, where the student sees it.
 */
@Target(TYPE)
@Retention(RUNTIME)
@Constraint(validatedBy = MaxDurationValidator.class)
@Documented
public @interface MaxDuration {

    /** Length in minutes of each block of the grid; must divide a day evenly. */
    int slotMinutes() default 30;

    String message() default "{constraints.maxDuration}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Longest class allowed, in hours. */
    int hours();
}
