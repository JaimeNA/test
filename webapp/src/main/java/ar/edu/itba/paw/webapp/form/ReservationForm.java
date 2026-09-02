package ar.edu.itba.paw.webapp.form;

import java.time.LocalDateTime;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

/** Formulario para solicitar una reserva de clase. */
public class ReservationForm {

    @NotBlank(message = "Ingresá tu nombre y apellido.")
    @Size(max = 120, message = "El nombre no puede pasar de 120 caracteres.")
    private String studentName;

    @NotBlank(message = "Ingresá tu email de contacto.")
    @Email(message = "El email no es válido.")
    @Size(max = 254, message = "El email no puede pasar de 254 caracteres.")
    private String studentEmail;

    @NotBlank(message = "Seleccioná el idioma de la clase.")
    private String languageCode;

    @NotNull(message = "Ingresá la fecha y hora de inicio.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startDateTime;

    @NotNull(message = "Ingresá la fecha y hora de fin.")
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

    public String getLanguageCode() {
        return trimmed(languageCode);
    }

    public void setLanguageCode(final String languageCode) {
        this.languageCode = languageCode;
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
