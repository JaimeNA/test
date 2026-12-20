package ar.edu.itba.paw.webapp.auth;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.GrantedAuthority;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.User;

public class PawUserDetails extends org.springframework.security.core.userdetails.User {

    private static final long serialVersionUID = 1L;

    // Spring requires a non-null password; principals rebuilt from a token have none.
    private static final String NO_PASSWORD = "";

    private final long id;

    /**
     * Copy of the stored hash. Spring's User erases its own password once the authentication
     * succeeds (CredentialsContainer), and the refresh token fingerprint is computed after that.
     * Null when the principal comes from an access token.
     */
    private final String passwordHash;

    public PawUserDetails(final User user) {
        super(String.valueOf(user.getUserId()), user.getPassword(), buildAuthorities(user));
        this.id = user.getUserId();
        this.passwordHash = user.getPassword();
    }

    private PawUserDetails(final long id, final Collection<? extends GrantedAuthority> authorities) {
        super(String.valueOf(id), NO_PASSWORD, authorities);
        this.id = id;
        this.passwordHash = null;
    }
    
    /** Access token: the id and the authorities travel in the claims, so no database access. */
    public static PawUserDetails fromToken(final long id, final Collection<? extends GrantedAuthority> authorities) {
        return new PawUserDetails(id, authorities);
    }

    public long getId() {
        return id;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    private static Collection<? extends GrantedAuthority> buildAuthorities(final User user) {
        final List<GrantedAuthority> authorities = new ArrayList<>();
        for (final Role role : user.getRoles()) {
            authorities.add(new SimpleGrantedAuthority(role.authority()));
        }
        return authorities;
    }
}
