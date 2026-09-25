package ar.edu.itba.paw.webapp.form;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhoto;
import ar.edu.itba.paw.webapp.form.validation.RegionTimeZone;

// No message="..." here: the error shows via the Spring-generated code
// (e.g. NotBlank.editProfileForm.name) resolved against messages.properties
// — see T5.3. locale is an unqualified NotNull: this form only ever
// round-trips it as a hidden field (no editable widget yet), so a missing
// value there means tampering, not a user mistake. The type itself (not a
// bare String) is what rejects a tampered code that is not one of the site's
// supported locales: Spring's enum converter fails the bind with a
// "typeMismatch" field error instead of letting an arbitrary string reach
// the account row (H2.5 regression: a value like "xx" used to be stored and
// then used to pick a mail bundle, or one over 10 chars broke users.locale's
// VARCHAR(10) with a raw 500).
/** The account of the logged-in user: {@code /profile}. */
public class EditProfileForm {

    @NotBlank
    @Size(max = 120)
    private String name;

    @NotNull
    private AppLocale locale;

    /** Picked from the region list the page offers; Spring binds the id to the zone itself. */
    @NotNull
    @RegionTimeZone
    private ZoneId timezone;

    @ProfilePhoto
    private MultipartFile profilePhoto;

    // No @NotNull: saying which language is native is optional.
    private Language nativeLanguage;

    @Valid
    private List<StudentLanguageForm> languages = new ArrayList<>();

    /** Prefilled with the principal's current values, never another user's. */
    public static EditProfileForm of(final User currentUser) {
        final EditProfileForm form = new EditProfileForm();
        form.setName(currentUser.getName());
        form.setLocale(AppLocale.fromCode(currentUser.getLocale()));
        form.setTimezone(currentUser.getTimezone());
        form.setNativeLanguage(currentUser.getNativeLanguage());
        return form;
    }

    public String getName() { return trimmed(name); }
    public void setName(final String name) { this.name = name; }

    public AppLocale getLocale() { return locale; }
    public void setLocale(final AppLocale locale) { this.locale = locale; }

    public ZoneId getTimezone() { return timezone; }
    public void setTimezone(final ZoneId timezone) { this.timezone = timezone; }

    public MultipartFile getProfilePhoto() { return profilePhoto; }
    public void setProfilePhoto(final MultipartFile profilePhoto) { this.profilePhoto = profilePhoto; }

    public Language getNativeLanguage() { return nativeLanguage; }
    public void setNativeLanguage(final Language nativeLanguage) { this.nativeLanguage = nativeLanguage; }

    public List<StudentLanguageForm> getLanguages() { return languages; }
    public void setLanguages(final List<StudentLanguageForm> languages) { this.languages = languages; }

    /** Null when no new photo was uploaded: the service keeps the current one. */
    public byte[] getProfilePhotoBytes() {
        if (profilePhoto == null || profilePhoto.isEmpty()) {
            return null;
        }
        try {
            return profilePhoto.getBytes();
        } catch (final IOException e) {
            throw new UncheckedIOException("Could not read the uploaded profile photo", e);
        }
    }

    private static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }
}
