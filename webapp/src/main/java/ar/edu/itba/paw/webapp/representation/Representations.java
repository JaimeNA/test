package ar.edu.itba.paw.webapp.representation;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

import javax.ws.rs.core.EntityTag;

/** What every representation renders the same way: instants and entity tags. */
final class Representations {

    private Representations() {
    }

    /**
     * Renders an instant in UTC, so one instant always gives one string, whether it came from a
     * request (with the client's offset) or from the database (with the JVM's zone). Showing it in
     * the user's zone is the SPA's job. Null stays null.
     */
    static String instant(final OffsetDateTime instant) {
        return instant == null ? null
                : DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(instant.toInstant().atOffset(ZoneOffset.UTC));
    }

    /**
     * A strong tag over the given parts. A digest, not {@code Objects.hash}: the hash of an enum
     * changes with each JVM start, and 32 bits can collide into a stale 304.
     */
    static EntityTag strongTag(final String... parts) {
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(String.join("\0", parts).getBytes(StandardCharsets.UTF_8));
            return new EntityTag(HexFormat.of().formatHex(digest));
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every JVM implements SHA-256", e);
        }
    }
}
