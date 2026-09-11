package ar.edu.itba.paw.webapp.form;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import javax.validation.constraints.Pattern;

public class LoginForm {

    // No message="..." on these: the error shows via the Spring-generated
    // code (e.g. NotBlank.email) resolved against messages.properties, same
    // mechanism as ReservationForm/RegisterForm — see T5.3.
    // @NotBlank alone (no @NotEmpty too): stacking both on the same field
    // made an empty string violate both at once, and which one Hibernate
    // reports first isn't deterministic — NotBlank already implies NotEmpty.
    @Email
    @NotBlank
    @Size(max = 254)
    private String email;

    @NotBlank
    @Size(min = 0, max = 100)
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")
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