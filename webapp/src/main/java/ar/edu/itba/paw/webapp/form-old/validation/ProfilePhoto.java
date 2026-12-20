package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/**
 * The file, if one was sent, must be an image in a supported format and must
 * not exceed the maximum size.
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
