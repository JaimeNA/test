package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/** A tutor who teaches in person has to say in which neighborhood; an online-only one does not. */
@Documented
@Constraint(validatedBy = NeighborhoodRequiredWhenPresencialValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface NeighborhoodRequiredWhenPresencial {

    String message() default "Elegí el barrio donde das clase.";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
