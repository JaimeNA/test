package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import javax.validation.constraints.Pattern;

public class LoginForm {

    @Email(message = "{email.authForm.email}")
    @NotBlank(message = "{notBlank.authForm.email}")
    @NotEmpty(message = "{notEmpty.authForm.email}")
    @Size(max = 254)
    private String email;

    @NotBlank(message = "{notBlank.authForm.password}")
    @Size(min = 0, max = 100, message = "{size.authForm.password}")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
        message = "{pattern.authForm.password}"
    )
    private String password;
    private boolean rememberMe;

    // Getters & Setters
    public String getEmail() { 
        return email; 
    }

    public String getPassword() { 
        return password; 
    }
    
    public boolean getRememberMe() {
        return rememberMe;
    }

    public void setEmail(String email) { 
        this.email = email; 
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setRememberMe(boolean rememberMe) {
        this.rememberMe = rememberMe;
    }
}