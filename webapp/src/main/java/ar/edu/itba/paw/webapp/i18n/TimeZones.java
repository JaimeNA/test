package ar.edu.itba.paw.webapp.i18n;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The zones a person can pick or a browser can report: the region ids of the
 * tz database ({@code Area/City}), which are the ones people recognise. Fixed
 * offsets, {@code Etc/GMT+3} and the legacy aliases are left out: they are
 * valid {@link ZoneId}s but nobody lives in one.
 */
public final class TimeZones {

    private static final Set<String> AREAS = Set.of(
            "Africa", "America", "Antarctica", "Arctic", "Asia", "Atlantic", "Australia", "Europe", "Indian", "Pacific");

    private static final Set<String> REGION_IDS = ZoneId.getAvailableZoneIds().stream()
            .filter(id -> AREAS.contains(id.substring(0, Math.max(id.indexOf('/'), 0))))
            .collect(Collectors.toUnmodifiableSet());

    private static final String OFFSET_PREFIX = "GMT";
    private static final String ZERO_OFFSET = "+00:00";

    private TimeZones() {
    }

    /**
     * Every region, for a picker: west to east by the offset they have right
     * now, then by city. Recomputed on each call, since daylight saving moves
     * zones around twice a year.
     */
    public static List<ZoneId> regionsByOffset() {
        final Instant now = Instant.now();
        return REGION_IDS.stream()
                .map(ZoneId::of)
                .sorted(Comparator.comparing((ZoneId zone) -> zone.getRules().getOffset(now)).reversed()
                        .thenComparing(TimeZones::city))
                .collect(Collectors.toUnmodifiableList());
    }

    public static boolean isRegion(final ZoneId zone) {
        return zone != null && REGION_IDS.contains(zone.getId());
    }

    /** The region zone an untrusted string names, or empty when it names none. */
    public static Optional<ZoneId> regionOf(final String id) {
        return id != null && REGION_IDS.contains(id) ? Optional.of(ZoneId.of(id)) : Optional.empty();
    }

    /**
     * What a person reads instead of the raw tz id, e.g.
     * {@code (GMT-03:00) Buenos Aires — Hora de Argentina}: the offset it has
     * right now, the city the id names, and the zone's name in the reader's
     * language (from the JDK's CLDR data). Exposed to the JSPs as
     * {@code paw:zoneName}.
     */
    public static String displayName(final ZoneId zone, final Locale locale) {
        if (zone == null) {
            return "";
        }
        final String name = zone.getDisplayName(TextStyle.FULL, locale);
        return "(" + OFFSET_PREFIX + offset(zone) + ") " + city(zone) + " — "
                + name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }

    private static String offset(final ZoneId zone) {
        final ZoneOffset offset = zone.getRules().getOffset(Instant.now());
        return ZoneOffset.UTC.equals(offset) ? ZERO_OFFSET : offset.getId();
    }

    /** The last segment of the id, the city: {@code America/Argentina/Buenos_Aires} → {@code Buenos Aires}. */
    private static String city(final ZoneId zone) {
        final String id = zone.getId();
        return id.substring(id.lastIndexOf('/') + 1).replace('_', ' ');
    }
}
