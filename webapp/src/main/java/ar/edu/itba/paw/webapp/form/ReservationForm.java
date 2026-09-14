package ar.edu.itba.paw.webapp.form;

import java.time.OffsetDateTime;

import javax.validation.constraints.NotNull;

import org.springframework.format.annotation.DateTimeFormat;

import ar.edu.itba.paw.model.Language;

import ar.edu.itba.paw.webapp.form.validation.MaxTime;

/**
 * Booking request for a class: {@code POST /tutors/{id}/reservar}. The
 * student is always the authenticated principal (never a field on this
 * form): the endpoint requires login, so who is booking is read from
 * {@code currentUser}, not typed by hand.
 *
 * <p>The constraints carry no message of their own. What the student reads is
 * a key of the view bundles ({@code NotNull.reservationForm.language} and
 * friends), so the same error is written once and comes out in the locale of
 * the page.</p>
 *
 * <p>The picked span travels as an instant pair: the page writes the offset of
 * the zone the agenda is painted in into these two hidden fields, so the block
 * the student clicked is the block the service books.</p>
 */
@MaxTime(
    start = "startDateTime",
    end = "endDateTime",
    maxHours = 3
)
public class ReservationForm {

    @NotNull
    private Language language;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime startDateTime;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime endDateTime;

    public Language getLanguage() {
        return language;
    }

    public void setLanguage(final Language language) {
        this.language = language;
    }

    public OffsetDateTime getStartDateTime() {
        return startDateTime;
    }

    public void setStartDateTime(final OffsetDateTime startDateTime) {
        this.startDateTime = startDateTime;
    }

    public OffsetDateTime getEndDateTime() {
        return endDateTime;
    }

    public void setEndDateTime(final OffsetDateTime endDateTime) {
        this.endDateTime = endDateTime;
    }
}
