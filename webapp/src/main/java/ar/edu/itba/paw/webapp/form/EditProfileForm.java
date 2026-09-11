package ar.edu.itba.paw.webapp.form;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhoto;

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

    @ProfilePhoto
    private MultipartFile profilePhoto;

    // Sin @NotNull: decir el idioma nativo es opcional.
    private Language nativeLanguage;

    @Valid
    private List<StudentLanguageForm> languages = new ArrayList<>();

    /** Precargado con los valores actuales del principal, nunca de otro usuario. */
    public static EditProfileForm of(final User currentUser) {
        final EditProfileForm form = new EditProfileForm();
        form.setName(currentUser.getName());
        form.setDescription(currentUser.getDescription());
        form.setLocale(currentUser.getLocale());
        form.setTimezone(currentUser.getTimezone());
        form.setNativeLanguage(currentUser.getNativeLanguage());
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

    public MultipartFile getProfilePhoto() { return profilePhoto; }
    public void setProfilePhoto(final MultipartFile profilePhoto) { this.profilePhoto = profilePhoto; }

    public Language getNativeLanguage() { return nativeLanguage; }
    public void setNativeLanguage(final Language nativeLanguage) { this.nativeLanguage = nativeLanguage; }

    public List<StudentLanguageForm> getLanguages() { return languages; }
    public void setLanguages(final List<StudentLanguageForm> languages) { this.languages = languages; }

    /** Null cuando no se subio una foto nueva: el service conserva la actual. */
    public byte[] getProfilePhotoBytes() {
        if (profilePhoto == null || profilePhoto.isEmpty()) {
            return null;
        }
        try {
            return profilePhoto.getBytes();
        } catch (final IOException e) {
            throw new UncheckedIOException("No se pudo leer la foto de perfil subida", e);
        }
    }

    private static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }
}
