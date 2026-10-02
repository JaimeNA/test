package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

import ar.edu.itba.paw.webapp.form.validation.FieldMatch;

public class ForgotPasswordForm {

    @Email
    @NotBlank
    @Size(max = 254)
    private String email;

    public String getEmail() {
        return trimmed(email);
    }

    public void setEmail(final String email) {
        this.email = email;
    }

    private static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }
}
