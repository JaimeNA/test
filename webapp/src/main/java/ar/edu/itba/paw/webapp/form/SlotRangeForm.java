package ar.edu.itba.paw.webapp.form;

import java.time.OffsetDateTime;

import javax.ws.rs.QueryParam;

import ar.edu.itba.paw.webapp.form.validation.ValidSlotRange;

/**
 * The query string of {@code GET /tutors/{id}/slots}, injected with {@code @BeanParam}: the
 * instants the range starts at and ends before. Both are optional; where the range starts by
 * default is the service's call.
 */
@ValidSlotRange
public class SlotRangeForm {

    @QueryParam("from")
    private OffsetDateTime from;

    @QueryParam("to")
    private OffsetDateTime to;

    public OffsetDateTime getFrom() { return from; }

    public OffsetDateTime getTo() { return to; }
}
