package ar.edu.itba.paw.webapp.form;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

import org.springframework.format.annotation.DateTimeFormat;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.TimeSlot;
import ar.edu.itba.paw.webapp.form.validation.MaxDuration;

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
 * <p>What travels is the run the student drew on the grid - the date of the
 * column and the first and last block boundaries - and not an instant: the
 * grid is painted on the viewer's clock, so the server turns the run into an
 * instant with that same zone ({@link #startAt}, {@link #endAt}) and no date
 * arithmetic happens in the browser.</p>
 */
@MaxDuration(hours = ReservationForm.MAX_HOURS)
public class ReservationForm {

    /** Longest class a student can book in one go. */
    public static final int MAX_HOURS = 3;

    @NotNull
    private Language language;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    /** Boundary the run starts at: 0 is 00:00, 47 is 23:30. */
    @NotNull
    @Min(0)
    @Max(TimeSlot.SLOTS_PER_DAY - 1)
    private Integer fromSlot;

    /** Boundary the run ends at (exclusive): 48 is midnight of the day after. */
    @NotNull
    @Min(1)
    @Max(TimeSlot.SLOTS_PER_DAY)
    private Integer toSlot;

    public Language getLanguage() {
        return language;
    }

    public void setLanguage(final Language language) {
        this.language = language;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(final LocalDate date) {
        this.date = date;
    }

    public Integer getFromSlot() {
        return fromSlot;
    }

    public void setFromSlot(final Integer fromSlot) {
        this.fromSlot = fromSlot;
    }

    public Integer getToSlot() {
        return toSlot;
    }

    public void setToSlot(final Integer toSlot) {
        this.toSlot = toSlot;
    }

    /** The instant the run starts at, read on the clock the grid was painted in. */
    public OffsetDateTime startAt(final ZoneId zone) {
        return TimeSlot.boundaryAt(date, fromSlot, zone);
    }

    /** The instant the run ends at, read on the clock the grid was painted in. */
    public OffsetDateTime endAt(final ZoneId zone) {
        return TimeSlot.boundaryAt(date, toSlot, zone);
    }
}
