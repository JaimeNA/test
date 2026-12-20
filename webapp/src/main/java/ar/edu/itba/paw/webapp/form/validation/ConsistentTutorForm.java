package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/**
 * The rules of a tutor profile that involve more than one field. Each broken
 * rule is reported on the field the client has to change, with its own message.
 */
@Documented
@Constraint(validatedBy = ConsistentTutorFormValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ConsistentTutorForm {

    String message() default "{api.error.invalidInput}";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
