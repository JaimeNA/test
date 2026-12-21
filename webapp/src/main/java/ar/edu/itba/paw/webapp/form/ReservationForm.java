package ar.edu.itba.paw.webapp.form;

import java.time.OffsetDateTime;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.webapp.form.validation.IsoOffsetDateTime;
import ar.edu.itba.paw.webapp.representation.ApiPaths;

/**
 * The body of {@code POST /reservations}: the link of the tutor (the client never builds ids), the
 * language and the span. Instants are strings since MOXy cannot reflect into java.time; the typed
 * values come out through methods that are not bean properties. Whether the span fits the tutor's
 * agenda is the service's call.
 */
public class ReservationForm {

    /** Up to 18 digits, so the id always fits a long. */
    private static final String TUTOR_URI = "https?://.+/" + ApiPaths.TUTORS + "/\\d{1,18}/?";

    @NotNull
    @Pattern(regexp = TUTOR_URI, message = "{api.validation.reservation.tutor}")
    private String tutor;

    @NotNull
    private Language language;

    @NotNull
    @IsoOffsetDateTime
    private String start;

    @NotNull
    @IsoOffsetDateTime
    private String end;

    public ReservationForm() {
        // For MOXy.
    }

    /** The id in the last segment of the tutor's link; only for a form that passed validation. */
    public long tutorId() {
        final String path = tutor.endsWith("/") ? tutor.substring(0, tutor.length() - 1) : tutor;
        return Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
    }

    public OffsetDateTime startInstant() {
        return OffsetDateTime.parse(start);
    }

    public OffsetDateTime endInstant() {
        return OffsetDateTime.parse(end);
    }

    public String getTutor() { return tutor; }
    public void setTutor(final String tutor) { this.tutor = tutor; }

    public Language getLanguage() { return language; }
    public void setLanguage(final Language language) { this.language = language; }

    public String getStart() { return start; }
    public void setStart(final String start) { this.start = start; }

    public String getEnd() { return end; }
    public void setEnd(final String end) { this.end = end; }
}
