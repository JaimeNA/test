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

    /**
     * Role name ({@code hasRole(UNVERIFIED)}) of a signed-in account that has
     * not verified its email yet. It is not a {@link Role}: it lives only in the
     * session, derived from {@code users.enabled}, never in the roles table.
     */
    public static final String UNVERIFIED = "UNVERIFIED";

    private final User user;

    public PawUserDetails(final User user) {
        super(user.getEmail(), user.getPassword(), buildAuthorities(user));
        this.user = user;
    }

    public User getUser() {
        return user;
    }

    private static Collection<? extends GrantedAuthority> buildAuthorities(final User user) {
        // Alone, without the account's roles: no rule of WebAuthConfig grants
        // anything to an unverified account unless it names this authority.
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            return Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + UNVERIFIED));
        }
        final List<GrantedAuthority> authorities = new ArrayList<>();
        for (final Role role : user.getRoles()) {
            authorities.add(new SimpleGrantedAuthority(role.authority()));
        }
        return authorities;
    }
}
