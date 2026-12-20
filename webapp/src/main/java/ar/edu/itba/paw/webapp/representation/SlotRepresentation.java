package ar.edu.itba.paw.webapp.representation;

import java.time.format.DateTimeFormatter;

import ar.edu.itba.paw.model.dto.SlotDTO;

/**
 * A block of a tutor's agenda on a concrete day ({@link ApiMediaTypes#SLOT}). A class is booked
 * as a run of available blocks. The instants are ISO-8601 with offset; showing them on the
 * student's clock is the SPA's job.
 */
public class SlotRepresentation {

    /** ISO-8601 with offset, as Strings: MOXy has no mapping for java.time. */
    private String start;
    private String end;
    /** False when a class already takes the block. */
    private boolean available;

    public SlotRepresentation() {
        // For MOXy.
    }

    public static SlotRepresentation of(final SlotDTO slot) {
        final SlotRepresentation representation = new SlotRepresentation();
        representation.start = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(slot.getStart());
        representation.end = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(slot.getEnd());
        representation.available = slot.isAvailable();
        return representation;
    }

    public String getStart() { return start; }
    public void setStart(final String start) { this.start = start; }

    public String getEnd() { return end; }
    public void setEnd(final String end) { this.end = end; }

    public boolean isAvailable() { return available; }
    public void setAvailable(final boolean available) { this.available = available; }
}
