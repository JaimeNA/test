package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/**
 * El archivo, si vino alguno, tiene que ser una imagen de un formato soportado
 * y no pasarse del tamano maximo.
 */
@Documented
@Constraint(validatedBy = ProfilePhotoValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface ProfilePhoto {

    String message() default "Subí una imagen JPG, PNG o WEBP de hasta 5 MB.";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
