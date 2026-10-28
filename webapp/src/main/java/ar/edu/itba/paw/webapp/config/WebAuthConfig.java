package ar.edu.itba.paw.webapp.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.WebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StreamUtils;

import ar.edu.itba.paw.model.Role;

@Configuration
@EnableWebSecurity
@ComponentScan("ar.edu.itba.paw.webapp.auth")
@Import(MethodSecurityConfig.class)
public class WebAuthConfig extends WebSecurityConfigurerAdapter  {

    // Untracked file (see .gitignore): a key in the repo would let anyone
    // forge remember-me tokens.
    @Value("classpath:rememberme.key")
    private Resource rememberMeKey;

    @Autowired
    private UserDetailsService userDetailsService;

    @Override
    protected void configure(final HttpSecurity http) throws Exception {
        http.userDetailsService(userDetailsService)
            .sessionManagement()
                .invalidSessionUrl("/login")
            .and().authorizeRequests()
                .antMatchers(HttpMethod.GET, 
                    "/", 
                    "/assistant", 
                    "/tutors/**", 
                    "/images/**", 
                    "/verification-status",
                    "/verify-email").permitAll()
                .antMatchers(
                    "/login", 
                    "/register", 
                    "/forgot-password", 
                    "/reset-password"
                    ).anonymous()
                .antMatchers(HttpMethod.GET, 
                    "/classes", 
                    "/not-verified"
                    ).authenticated()
                // No method filter: the GET form and its POST share the rule.
                .antMatchers("/new-tutor").authenticated()
                // The caller's own profile: no id in the URL, so being a tutor is the whole rule.
                .antMatchers("/tutor/profile/**").hasRole(Role.TUTOR.name())
                .antMatchers(HttpMethod.POST, "/tutors/*/favorite", "/tutors/*/unfavorite").authenticated()
                .antMatchers(HttpMethod.POST, "/notifications/*/open", "/notifications/read-all").authenticated()
                .anyRequest().authenticated()
            .and().formLogin()
                .loginPage("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/", false)
            .and().rememberMe()
                .rememberMeParameter("rememberMe")
                .userDetailsService(userDetailsService)
                .key(readRememberMeKey())
                .tokenValiditySeconds((int) TimeUnit.DAYS.toSeconds(15))
            .and().logout()
                .logoutUrl("/logout")
                // "?logout" (not plain "/login") so login.jsp's
                // param.logout check has something to find: login.jsp
                // already had a ready success banner that this URL never
                // triggered.
                .logoutSuccessUrl("/login?logout")
            .and().exceptionHandling()
                .accessDeniedPage("/403")
            .and().csrf().disable();
    }

    private String readRememberMeKey() {
        try (InputStream in = rememberMeKey.getInputStream()) {
            return StreamUtils.copyToString(in, StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read remember-me key from " + rememberMeKey.getDescription(), e);
        }
    }

    @Override
    public void configure(final WebSecurity web) throws Exception {
        web.ignoring().antMatchers("/assets/**");
    }

    @Bean
    static public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}