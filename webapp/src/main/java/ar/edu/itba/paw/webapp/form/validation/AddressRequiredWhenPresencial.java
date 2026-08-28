package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/** Un tutor presencial tiene que decir donde da clase; uno virtual no. */
@Documented
@Constraint(validatedBy = AddressRequiredWhenPresencialValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface AddressRequiredWhenPresencial {

    String message() default "Indicá la dirección donde das clase.";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
