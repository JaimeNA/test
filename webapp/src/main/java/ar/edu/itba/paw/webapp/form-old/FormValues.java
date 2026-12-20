package ar.edu.itba.paw.webapp.form;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.model.dto.FileContentDTO;
import ar.edu.itba.paw.webapp.form.validation.FileFormat;

/**
 * Normalizations several forms need, kept in one place so they cannot drift
 * apart. Each form decides which of its fields to run through them, in its
 * getters.
 */
public final class FormValues {

    private FormValues() {
    }

    /** The value without surrounding whitespace; {@code null} stays {@code null}. */
    public static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }

    /**
     * The uploaded file with the content type detected from its bytes, or
     * {@code null} when no file was uploaded. Only for fields whose validator
     * already rejected any format outside {@code accepted}.
     */
    public static FileContentDTO fileOf(final MultipartFile file, final Set<FileFormat> accepted) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        final byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (final IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
        final FileFormat format = FileFormat.detect(bytes, accepted)
                .orElseThrow(() -> new IllegalStateException("Upload reached the form without a validated file format"));
        return new FileContentDTO(bytes, format.getContentType());
    }
}
