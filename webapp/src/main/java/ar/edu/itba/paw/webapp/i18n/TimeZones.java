package ar.edu.itba.paw.webapp.i18n;

import java.time.ZoneId;
import java.util.List;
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

    private static final List<String> REGION_IDS = ZoneId.getAvailableZoneIds().stream()
            .filter(id -> AREAS.contains(id.substring(0, Math.max(id.indexOf('/'), 0))))
            .sorted()
            .collect(Collectors.toUnmodifiableList());

    private static final Set<String> REGION_ID_SET = Set.copyOf(REGION_IDS);

    private TimeZones() {
    }

    /** Every region id, sorted, for a picker. */
    public static List<String> regionIds() {
        return REGION_IDS;
    }

    public static boolean isRegion(final ZoneId zone) {
        return zone != null && REGION_ID_SET.contains(zone.getId());
    }

    /** The region zone an untrusted string names, or empty when it names none. */
    public static Optional<ZoneId> regionOf(final String id) {
        return id != null && REGION_ID_SET.contains(id) ? Optional.of(ZoneId.of(id)) : Optional.empty();
    }
}
