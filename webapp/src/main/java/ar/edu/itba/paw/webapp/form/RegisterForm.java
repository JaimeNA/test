package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import javax.validation.constraints.Pattern;

import org.springframework.web.multipart.MultipartFile;

import ar.edu.itba.paw.model.dto.FileContentDTO;

import ar.edu.itba.paw.webapp.form.validation.FileFormat;
import ar.edu.itba.paw.webapp.form.validation.FieldMatch;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhoto;

// No message="..." anywhere here: every error shows via the Spring-generated
// code (e.g. NotBlank.registerForm.name, FieldMatch.confirmPassword) resolved
// against messages.properties — see T5.3.
@FieldMatch(first = "password", second = "confirmPassword")
public class RegisterForm {

    @NotBlank
    @Size(max = 25)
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
        return FormValues.trimmed(name);
    }

    public void setName(final String name) {
        this.name = name;
    }

    public String getEmail() {
        return FormValues.trimmed(email);
    }

    public void setEmail(final String email) {
        this.email = email;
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
     * Returns the uploaded photo, or {@code null} if no file was uploaded.
     */
    public FileContentDTO getProfilePhotoContent() {
        return FormValues.fileOf(profilePhoto, FileFormat.IMAGES);
    }
}