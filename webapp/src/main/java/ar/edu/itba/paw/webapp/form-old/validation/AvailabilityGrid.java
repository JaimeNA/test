package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/** The weekly grid is a full 7 by 48 with at least one block marked. */
@Documented
@Constraint(validatedBy = AvailabilityGridValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AvailabilityGrid {

    /** Length in minutes of each block of the grid; must divide a day evenly. */
    int slotMinutes() default 30;

    String message() default "{AvailabilityGrid}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}