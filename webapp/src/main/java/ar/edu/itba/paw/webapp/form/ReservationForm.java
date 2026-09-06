package ar.edu.itba.paw.webapp.form;

import java.time.LocalDateTime;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

import ar.edu.itba.paw.model.Language;

/**
 * Booking request for a class: {@code POST /tutors/{id}/reservar}.
 *
 * <p>The constraints carry no message of their own. What the student reads is
 * a key of the view bundles ({@code NotBlank.reservationForm.studentName} and
 * friends), so the same error is written once and comes out in the locale of
 * the page.</p>
 */
public class ReservationForm {

    @NotBlank
    @Size(max = 120)
    private String studentName;

    @NotBlank
    @Email
    @Size(max = 254)
    private String studentEmail;

    @NotNull
    private Language language;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startDateTime;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endDateTime;

    public String getStudentName() {
        return trimmed(studentName);
    }

    public void setStudentName(final String studentName) {
        this.studentName = studentName;
    }

    public String getStudentEmail() {
        return trimmed(studentEmail);
    }

    public void setStudentEmail(final String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public Language getLanguage() {
        return language;
    }

    public void setLanguage(final Language language) {
        this.language = language;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public void setStartDateTime(final LocalDateTime startDateTime) {
        this.startDateTime = startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public void setEndDateTime(final LocalDateTime endDateTime) {
        this.endDateTime = endDateTime;
    }

    private static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }
}
