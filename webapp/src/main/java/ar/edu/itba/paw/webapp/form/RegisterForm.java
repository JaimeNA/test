package ar.edu.itba.paw.webapp.form;

import java.io.IOException;
import java.io.UncheckedIOException;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import javax.validation.constraints.Pattern;

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.webapp.form.validation.FieldMatch;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhoto;

// No message="..." anywhere here: every error shows via the Spring-generated
// code (e.g. NotBlank.registerForm.name, FieldMatch.confirmPassword) resolved
// against messages.properties — see T5.3.
@FieldMatch(first = "password", second = "confirmPassword")
public class RegisterForm {

    @NotBlank
    @Size(max = 100)
    private String name;

    // @NotBlank alone (no @NotEmpty too): stacking both on the same field
    // made an empty string violate both at once, and which one Hibernate
    // reports first isn't deterministic — NotBlank already implies NotEmpty.
    @Email
    @NotBlank
    @Size(max = 254)
    private String email;

    @NotBlank
    @Size(min = 8, max = 100)
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")
    private String password;

    @NotBlank
    private String confirmPassword;

    @ProfilePhoto
    private MultipartFile profilePhoto;

    public RegisterForm() {
    }

    public String getName() {
        return trimmed(name);
    }

    public void setName(final String name) {
        this.name = name;
    }

    public String getEmail() {
        return trimmed(email);
    }

    public void setEmail(final String email) {
        this.email = email;
    }

    private static String trimmed(final String value) {
        return value == null ? null : value.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(final String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(final String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public MultipartFile getProfilePhoto() {
        return profilePhoto;
    }

    public void setProfilePhoto(final MultipartFile profilePhoto) {
        this.profilePhoto = profilePhoto;
    }

    /**
     * Returns the uploaded photo bytes, or {@code null} if no file was uploaded.
     */
    public byte[] getProfilePhotoBytes() {
        if (profilePhoto == null || profilePhoto.isEmpty()) {
            return null;
        }
        try {
            return profilePhoto.getBytes();
        } catch (final IOException e) {
            throw new UncheckedIOException("Could not read uploaded profile photo", e);
        }
    }
}