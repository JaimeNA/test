package ar.edu.itba.paw.webapp.form.validation;

import java.util.Optional;

/**
 * Image formats accepted for uploads. The real format is read from the
 * file's first bytes, not from the {@code Content-Type} the browser declares
 * (which the user can forge).
 */
public enum ImageFormat {

    PNG("image/png", new int[] { 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A }),
    JPEG("image/jpeg", new int[] { 0xFF, 0xD8, 0xFF }),
    WEBP("image/webp", new int[] { 0x52, 0x49, 0x46, 0x46 });

    private static final int WEBP_TAG_OFFSET = 8;
    private static final int[] WEBP_TAG = { 0x57, 0x45, 0x42, 0x50 };

    private final String contentType;
    private final int[] magic;

    ImageFormat(final String contentType, final int[] magic) {
        this.contentType = contentType;
        this.magic = magic;
    }

    public String getContentType() {
        return contentType;
    }

    /** The file's format, or empty if it is none of the accepted ones. */
    public static Optional<ImageFormat> detect(final byte[] bytes) {
        if (bytes == null) {
            return Optional.empty();
        }
        for (final ImageFormat format : values()) {
            if (format.matches(bytes)) {
                return Optional.of(format);
            }
        }
        return Optional.empty();
    }

    private boolean matches(final byte[] bytes) {
        if (!startsWith(bytes, magic, 0)) {
            return false;
        }
        // RIFF is a container for several formats: it is only WEBP if the tag says so.
        return this != WEBP || startsWith(bytes, WEBP_TAG, WEBP_TAG_OFFSET);
    }

    private static boolean startsWith(final byte[] bytes, final int[] expected, final int offset) {
        if (bytes.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((bytes[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
