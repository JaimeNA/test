package ar.edu.itba.paw.webapp.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.services.UserService;

@Component
public class PawUserDetailsService implements UserDetailsService {

    @Autowired
    private UserService userService;

    /** Login with email. */
    @Override
    public UserDetails loadUserByUsername(String email) {
        return userService.findByEmail(email)
                .map(PawUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("unknown user"));
    }

    /** Refresh tokens carry the id. */
    public PawUserDetails loadById(long id) {
        return userService.findById(id)
                .map(PawUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("unknown user"));
    }
}
