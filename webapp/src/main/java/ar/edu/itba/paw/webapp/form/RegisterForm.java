package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import javax.validation.constraints.Pattern;

import ar.edu.itba.paw.webapp.form.validation.FieldMatch;

@FieldMatch(
    first = "password",
    second = "confirmPassword",
    message = "{mismatch.authForm.password}"
)
public class RegisterForm {

    @NotBlank(message = "{notBlank.registerForm.name}")
    @Size(max = 100, message = "{size.registerForm.name}")
    private String name;

    @Email(message = "{email.authForm.email}")
    @NotBlank(message = "{notBlank.authForm.email}")
    @NotEmpty(message = "{notEmpty.authForm.email}")
    @Size(max = 254)
    private String email;

    @NotBlank(message = "{notBlank.authForm.password}")
    @Size(min = 8, max = 100, message = "{size.authForm.password}")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
        message = "{pattern.authForm.password}"
    )
    private String password;

    @NotBlank(message = "{notBlank.authForm.password}")
    private String confirmPassword;

    @Size(max = 500, message = "{size.registerForm.description}")
    private String description;

    public RegisterForm() {}

    public String getName() {
        return name;
    }

    public void setName(final String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(final String description) {
        this.description = description;
    }
}