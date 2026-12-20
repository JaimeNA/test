package ar.edu.itba.paw.webapp.form;
 
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
 
public class AssignAdminForm {
 
    @Email
    @NotBlank
    @Size(max = 254)
    private String email;
 
    public String getEmail() {
        return FormValues.trimmed(email);
    }
 
    public void setEmail(final String email) {
        this.email = email;
    }
}
 
