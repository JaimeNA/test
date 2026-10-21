package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.validation.Constraint;
import javax.validation.Payload;

/**
 * The file, if one was sent, must be a PDF or an image in a supported format
 * and must not exceed the maximum size. {@code TYPE_USE} so it can sit on the
 * values of a map: one optional certificate per language.
 */
@Documented
@Constraint(validatedBy = CertificateFileValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE })
@Retention(RetentionPolicy.RUNTIME)
public @interface CertificateFile {

    String message() default "{CertificateFile}";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };
}
