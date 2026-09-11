package ar.edu.itba.paw.webapp.auth;

import java.util.Collection;
import java.util.List;
import java.util.ArrayList;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.GrantedAuthority;

import ar.edu.itba.paw.model.User;

public class PawUserDetails extends org.springframework.security.core.userdetails.User {

    private static final long serialVersionUID = 1L;

    private final User user;

    public PawUserDetails(User user, List<String> roles) {
        super(
            user.getEmail(),
            user.getPassword(),
            buildAuthorities(roles)
        );
        this.user = user;
    }

    public PawUserDetails(
            final String email,
            final String password,
            final boolean enabled,
            final boolean accountNonExpired,
            final boolean credentialsNonExpired,
            final boolean accountNonLocked,
            final Collection<? extends GrantedAuthority> authorities,
            User user) {

        super(
                email,
                password,
                enabled,
                accountNonExpired,
                credentialsNonExpired,
                accountNonLocked,
                authorities
        );

        this.user = user;
    }

    public User getUser() {
        return user;
    }
    
    private static Collection<? extends GrantedAuthority> buildAuthorities(final List<String> roles) {
        final List<GrantedAuthority> authorities = new ArrayList<>();
        for (final String role : roles) {
            authorities.add(new SimpleGrantedAuthority(role));
        }
        return authorities;
    }
}