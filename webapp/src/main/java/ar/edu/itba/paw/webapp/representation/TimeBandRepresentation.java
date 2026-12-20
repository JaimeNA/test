package ar.edu.itba.paw.webapp.representation;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import ar.edu.itba.paw.model.TimeBand;
import ar.edu.itba.paw.model.WeeklyTimeRange;

/**
 * A band of the day used by the search filters, with its bounds as local
 * times ({@code HH:mm}) so the SPA can show them. The evening runs to the
 * end of the day, which travels as {@code 24:00}.
 */
public class TimeBandRepresentation {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final String END_OF_DAY = "24:00";

    private String code;
    private String start;
    private String end;

    public TimeBandRepresentation() {
        // For MOXy.
    }

    private TimeBandRepresentation(final TimeBand band) {
        this.code = band.name();
        this.start = format(band.getStart());
        this.end = format(band.getEnd());
    }

    public static List<TimeBandRepresentation> fromValues() {
        return Arrays.stream(TimeBand.values())
                .map(TimeBandRepresentation::new)
                .collect(Collectors.toList());
    }

    /** A time on a boundary of the half-hour slots ({@code Tutor.SLOT_MINUTES}), as {@link #format} writes it. */
    public static final String SLOT_TIME = "([01][0-9]|2[0-3]):(00|30)|24:00";

    static String format(final LocalTime time) {
        return WeeklyTimeRange.isEndOfDay(time) ? END_OF_DAY : time.format(TIME);
    }

    /** The inverse of {@link #format}, for a time that matches {@link #SLOT_TIME}. */
    public static LocalTime parse(final String time) {
        return END_OF_DAY.equals(time) ? WeeklyTimeRange.END_OF_DAY : LocalTime.parse(time, TIME);
    }

    public String getCode() { return code; }
    public void setCode(final String code) { this.code = code; }

    public String getStart() { return start; }
    public void setStart(final String start) { this.start = start; }

    public String getEnd() { return end; }
    public void setEnd(final String end) { this.end = end; }
}
