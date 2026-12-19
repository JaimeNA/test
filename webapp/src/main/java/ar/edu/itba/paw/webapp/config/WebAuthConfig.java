package ar.edu.itba.paw.webapp.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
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
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.access.RequestMatcherDelegatingAccessDeniedHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.util.StreamUtils;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.webapp.auth.PawUserDetails;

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

    /**
     * Signed in with a verified email. An unverified account only carries
     * {@link PawUserDetails#UNVERIFIED}, so the role rules already leave it
     * out; this is the rule for what any verified account can do.
     */
    private static final String VERIFIED =
            "isAuthenticated() and !hasRole('" + PawUserDetails.UNVERIFIED + "')";

    private static final String NOT_VERIFIED_PAGE = "/not-verified";

    @Override
    protected void configure(final HttpSecurity http) throws Exception {
        http.userDetailsService(userDetailsService)
            .sessionManagement()
                .invalidSessionUrl("/login")
            .and().authorizeRequests()
                // Public for everyone, verified or not, signed in or not.
                .antMatchers(HttpMethod.GET,
                    "/",
                    "/assistant",
                    "/tutors/**",
                    "/images/**",
                    "/verification-status",
                    "/verify-email").permitAll()
                .antMatchers("/400", "/403", "/404", "/405", "/500").permitAll()
                .antMatchers(
                    "/login",
                    "/register",
                    "/forgot-password",
                    "/reset-password"
                    ).anonymous()
                // Verified or not: a verified account that resends is logged out
                // by GlobalExceptionHandler, so that page can't be a 403.
                .antMatchers(NOT_VERIFIED_PAGE, "/send-verification-email").authenticated()
                .antMatchers(HttpMethod.GET, "/classes").access(VERIFIED)
                .antMatchers(HttpMethod.GET, "/calendar", "/calendar/month").access(VERIFIED)
                // No method filter: the GET form and its POST share the rule.
                .antMatchers("/new-tutor").access(VERIFIED)
                // The caller's own profile: no id in the URL, so being a tutor is the whole rule.
                .antMatchers("/tutor/profile/**").hasRole(Role.TUTOR.name())
                .antMatchers(HttpMethod.POST, "/tutors/*/favorite", "/tutors/*/unfavorite").access(VERIFIED)
                // Admin-only, here and not in the controllers so every access rule is in one place.
                // The /tutors/** permitAll above is GET only, so it does not cover these POSTs.
                // mvcMatchers, not antMatchers: it matches like the handler mapping, so a trailing slash
                // (/tutors/5/delete/) cannot slip past to the weaker anyRequest() rule.
                .antMatchers("/admin", "/admin/**").hasRole(Role.ADMIN.name())
                .mvcMatchers(HttpMethod.POST, "/tutors/{id}/delete", "/tutors/{id}/reviews/{reviewId}/delete").hasRole(Role.ADMIN.name())
                .antMatchers(HttpMethod.POST, "/notifications/*/open", "/notifications/read-all").access(VERIFIED)
                // TODO(auth): the API rules move to the stateless JWT chain, closed by default (denyAll).
                .antMatchers(HttpMethod.GET, "/api/tutors", "/api/tutors/*").permitAll()
                .antMatchers(HttpMethod.DELETE, "/api/tutors/*").hasRole(Role.ADMIN.name())
                .anyRequest().access(VERIFIED)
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
                .accessDeniedHandler(accessDeniedHandler())
            .and().csrf().disable();
    }

    /**
     * An unverified account is denied everything but its own pages: instead of
     * a 403 it gets the page that says why and lets it resend the email.
     * {@code isUserInRole} reads the same Authentication the rules above did.
     */
    private static AccessDeniedHandler accessDeniedHandler() {
        final AccessDeniedHandlerImpl forbidden = new AccessDeniedHandlerImpl();
        forbidden.setErrorPage("/403");

        final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();
        final LinkedHashMap<RequestMatcher, AccessDeniedHandler> handlers = new LinkedHashMap<>();
        handlers.put(request -> request.isUserInRole(PawUserDetails.UNVERIFIED),
                (request, response, e) -> redirectStrategy.sendRedirect(request, response, NOT_VERIFIED_PAGE));

        return new RequestMatcherDelegatingAccessDeniedHandler(handlers, forbidden);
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