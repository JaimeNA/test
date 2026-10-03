package ar.edu.itba.paw.webapp.form;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.springframework.web.multipart.MultipartFile;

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

    /** The uploaded file's bytes, or {@code null} when no file was uploaded. */
    public static byte[] bytesOf(final MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try {
            return file.getBytes();
        } catch (final IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
    }
}
