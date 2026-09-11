package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import ar.edu.itba.paw.model.User;

// No message="..." here: the error shows via the Spring-generated code
// (e.g. NotBlank.editProfileForm.name) resolved against messages.properties
// — see T5.3. locale/timezone are unqualified NotBlank: this form only ever
// round-trips them as hidden fields (no editable widget yet, H5.2 adds one),
// so a blank value here means tampering, not a user mistake.
/** Cuenta del usuario logueado: {@code /profile}. */
public class EditProfileForm {

    @NotBlank
    @Size(max = 120)
    private String name;

    @Size(max = 500)
    private String description;

    @NotBlank
    private String locale;

    @NotBlank
    private String timezone;

    /** Precargado con los valores actuales del principal, nunca de otro usuario. */
    public static EditProfileForm of(final User currentUser) {
        final EditProfileForm form = new EditProfileForm();
        form.setName(currentUser.getName());
        form.setDescription(currentUser.getDescription());
        form.setLocale(currentUser.getLocale());
        form.setTimezone(currentUser.getTimezone());
        return form;
    }

    public String getName() { return trimmed(name); }
    public void setName(final String name) { this.name = name; }

    public String getDescription() { return trimmed(description); }
    public void setDescription(final String description) { this.description = description; }

    public String getLocale() { return locale; }
    public void setLocale(final String locale) { this.locale = locale; }

    public String getTimezone() { return timezone; }
    public void setTimezone(final String timezone) { this.timezone = timezone; }

    private static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }
}
