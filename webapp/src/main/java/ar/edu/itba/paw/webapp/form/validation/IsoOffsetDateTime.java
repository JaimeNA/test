package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import javax.validation.Constraint;
import javax.validation.Payload;

/** A string holding an instant as ISO-8601 with offset ({@code 2026-12-21T10:00:00-03:00}). Null is valid. */
@Documented
@Constraint(validatedBy = IsoOffsetDateTimeValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface IsoOffsetDateTime {

    String message() default "{api.validation.instant}";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
