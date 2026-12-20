package ar.edu.itba.paw.model.dto;

import java.time.OffsetDateTime;

/**
 * One block of a tutor's agenda on a concrete day: the span it covers and
 * whether a student can still book it, or a class already takes it.
 */
public final class SlotDTO {

    private final OffsetDateTime start;
    private final OffsetDateTime end;
    private final boolean available;

    public SlotDTO(final OffsetDateTime start, final OffsetDateTime end, final boolean available) {
        this.start = start;
        this.end = end;
        this.available = available;
    }

    public OffsetDateTime getStart() {
        return start;
    }

    public OffsetDateTime getEnd() {
        return end;
    }

    public boolean isAvailable() {
        return available;
    }
}
