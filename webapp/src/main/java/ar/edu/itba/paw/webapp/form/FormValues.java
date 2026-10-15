package ar.edu.itba.paw.webapp.form;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.model.dto.ImageContentDTO;
import ar.edu.itba.paw.webapp.form.validation.ImageFormat;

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
     * The uploaded image with the content type detected from its bytes, or
     * {@code null} when no file was uploaded. Only for fields annotated with
     * {@code @ProfilePhoto}: the validator already rejected any other format.
     */
    public static ImageContentDTO imageOf(final MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        final byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (final IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
        final ImageFormat format = ImageFormat.detect(bytes)
                .orElseThrow(() -> new IllegalStateException("Upload reached the form without a validated image format"));
        return new ImageContentDTO(bytes, format.getContentType());
    }
}
