package ar.edu.itba.paw.webapp.form.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Set;

import javax.validation.Constraint;
import javax.validation.Payload;

import ar.edu.itba.paw.model.dto.FileContentDTO;

/**
 * The bytes of an uploaded file, if any came, are a file of the {@link Kind} the upload accepts,
 * recognized by its content (not by the type the client declares), and at most {@link #MAX_BYTES}.
 * Whether the file is required is {@code @NotNull}'s job.
 */
@Documented
@Constraint(validatedBy = UploadedFileValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface UploadedFile {

    /** The largest file any upload accepts. */
    long MAX_BYTES = 5L * 1024 * 1024;

    Kind value();

    String message() default "";

    Class<?>[] groups() default { };

    Class<? extends Payload>[] payload() default { };

    /** What an upload accepts, and the message that says so. */
    enum Kind {
        /** A profile photo. */
        IMAGE(FileFormat.IMAGES, "{api.validation.file.image}"),
        /** A certificate: an image or a PDF. */
        DOCUMENT(FileFormat.DOCUMENTS, "{api.validation.file.document}");

        private final Set<FileFormat> formats;
        private final String message;

        Kind(final Set<FileFormat> formats, final String message) {
            this.formats = formats;
            this.message = message;
        }

        public Set<FileFormat> getFormats() { return formats; }
        public String getMessage() { return message; }

        /** The file with the type its bytes show; only for bytes this kind already validated. */
        public FileContentDTO toContent(final byte[] bytes) {
            return new FileContentDTO(bytes, FileFormat.detect(bytes, formats)
                    .orElseThrow(IllegalStateException::new).getContentType());
        }
    }
}
