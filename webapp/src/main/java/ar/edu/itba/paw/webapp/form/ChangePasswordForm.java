package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

import ar.edu.itba.paw.webapp.form.validation.FieldMatch;

// No message="..." here: the error shows via the Spring-generated code
// (e.g. NotBlank.currentPassword, FieldMatch.confirmNewPassword) resolved
// against messages.properties — see T5.3.
/** Cambio de contraseña del usuario logueado: {@code /profile/password}. */
@FieldMatch(first = "newPassword", second = "confirmNewPassword")
public class ChangePasswordForm {

    @NotBlank
    private String currentPassword;

    @NotBlank
    @Size(min = 8, max = 100)
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")
    private String newPassword;

    @NotBlank
    private String confirmNewPassword;

    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(final String currentPassword) { this.currentPassword = currentPassword; }

    public String getNewPassword() { return newPassword; }
    public void setNewPassword(final String newPassword) { this.newPassword = newPassword; }

    public String getConfirmNewPassword() { return confirmNewPassword; }
    public void setConfirmNewPassword(final String confirmNewPassword) { this.confirmNewPassword = confirmNewPassword; }
}
