package ar.edu.itba.paw.webapp.form;

/**
 * Backing object for login.jsp's form tags only. The POST to /login never
 * reaches a controller: Spring Security's form login filter takes it and
 * authenticating the credentials is the whole check, so there are no
 * constraints to declare here (a format rule on the password would also lock
 * out accounts whose password predates it).
 */
public class LoginForm {

    private String email;

    private String password;

    private boolean rememberMe;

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

    public boolean getRememberMe() {
        return rememberMe;
    }

    public void setRememberMe(final boolean rememberMe) {
        this.rememberMe = rememberMe;
    }
}
