package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import javax.validation.Constraint;
import javax.validation.Payload;

import ar.edu.itba.paw.services.ReservationService;

/**
 * A range of slots: {@code to} only together with {@code from}, after it, and at most
 * {@link #maxDays} days later. Each broken rule is reported on the parameter to change.
 */
@Documented
@Constraint(validatedBy = ValidSlotRangeValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSlotRange {

    String message() default "{api.error.invalidInput}";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };

    /** The longest range, also shown in the message. */
    int maxDays() default ReservationService.MAX_SLOT_RANGE_DAYS;
}
