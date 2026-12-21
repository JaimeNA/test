package ar.edu.itba.paw.webapp.config;

import java.util.Arrays;
import java.util.Collections;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.http.HttpMethod;
import org.springframework.core.io.Resource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.builders.WebSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.webapp.auth.ApiAuthenticationEntryPoint;
import ar.edu.itba.paw.webapp.auth.ApiAccessDeniedHandler;
import ar.edu.itba.paw.webapp.auth.PawUserDetailsService;
import ar.edu.itba.paw.webapp.auth.BearerTokenFilter;
import ar.edu.itba.paw.webapp.auth.TokenIssuingBasicFilter;
import ar.edu.itba.paw.webapp.auth.TokenAuthenticationProvider;

/**
 * Every access decision lives here (rules per URL and verb) or in PawPermissionEvaluator
 * (ownership of a concrete resource). Nothing else checks access.
 */
@Configuration
@ComponentScan("ar.edu.itba.paw.webapp.auth")
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true, proxyTargetClass = true) // resources are classes, not interfaces
public class WebAuthConfig extends WebSecurityConfigurerAdapter {

    private static final String API_PATTERN = "/api/**";
    private static final String API_ROOT = "/api";

    @Autowired
    private PawUserDetailsService userDetailsService;

    @Autowired
    private ApiAuthenticationEntryPoint entryPoint;

    @Autowired
    private ApiAccessDeniedHandler accessDeniedHandler;

    @Autowired
    private BearerTokenFilter jwtTokenFilter;

    @Autowired
    private TokenIssuingBasicFilter tokenIssuingBasicFilter;

    @Autowired
    private TokenAuthenticationProvider tokenProvider;

    @Value("${app.base-url}")
    private String allowedOrigin;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @Override
    public AuthenticationManager authenticationManagerBean() throws Exception {
        return super.authenticationManagerBean();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        final CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Collections.singletonList(allowedOrigin));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept", "If-None-Match"));
        configuration.setExposedHeaders(Arrays.asList("X-Access-Token", "X-Refresh-Token", "Link", "Location", "ETag"));

        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration(API_PATTERN, configuration);
        return source;
    }

    @Override
    protected void configure(AuthenticationManagerBuilder auth) {
        final DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        auth.authenticationProvider(provider)       // Normal login
            .authenticationProvider(tokenProvider); // Token login
    }

    /** SPA files (everything outside /api) skip the filter chain entirely. */
    @Override
    public void configure(WebSecurity web) {
        web.ignoring().requestMatchers(new NegatedRequestMatcher(new AntPathRequestMatcher(API_PATTERN)));
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            .exceptionHandling()
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            .and()
            .authorizeRequests()
                // API root: public, and the request where the SPA sends its Basic credentials.
                .antMatchers(HttpMethod.GET, API_ROOT).permitAll()
                // EXAMPLES: replace with one explicit rule per endpoint and verb of your contract.
                .antMatchers(HttpMethod.POST, "/api/users").permitAll()
                .antMatchers(HttpMethod.GET, "/api/users/*", "/api/tutors", "/api/tutors/*", "/api/tutors/*/slots").permitAll()
                // A verified user's own profile; ownership is the resource's @PreAuthorize.
                .antMatchers(HttpMethod.PUT, "/api/users/*", "/api/tutors/*").hasRole(Role.STUDENT.name())
                .antMatchers(HttpMethod.PATCH, "/api/tutors/*").hasRole(Role.STUDENT.name())
                .antMatchers(HttpMethod.DELETE, "/api/tutors/*").hasRole(Role.ADMIN.name())
                // Reservations: a verified user's own classes; which ones is the resource's @PreAuthorize.
                .antMatchers(HttpMethod.GET, "/api/reservations").hasAnyRole(Role.STUDENT.name(), Role.ADMIN.name())
                .antMatchers(HttpMethod.GET, "/api/reservations/*").hasRole(Role.STUDENT.name())
                .antMatchers(HttpMethod.POST, "/api/reservations").hasRole(Role.STUDENT.name())
                .antMatchers(HttpMethod.GET, "/api/recurring-reservations").hasAnyRole(Role.STUDENT.name(), Role.ADMIN.name())
                .antMatchers(HttpMethod.GET, "/api/recurring-reservations/*").hasRole(Role.STUDENT.name())
                .antMatchers(HttpMethod.POST, "/api/recurring-reservations").hasRole(Role.STUDENT.name())
                // Catalogs: public.
                .antMatchers(HttpMethod.GET, "/api/languages", "/api/levels", "/api/categories",
                        "/api/modalities", "/api/time-bands", "/api/neighborhoods", "/api/neighborhoods/*").permitAll()
                // Certificates: visible as their tutor's profile is; a tutor uploads their own; the tutor
                // or an admin removes one (which one is the resource's @PreAuthorize).
                .antMatchers(HttpMethod.GET, "/api/certificates/*").permitAll()
                .antMatchers(HttpMethod.POST, "/api/certificates").hasRole(Role.TUTOR.name())
                .antMatchers(HttpMethod.DELETE, "/api/certificates/*").hasAnyRole(Role.TUTOR.name(), Role.ADMIN.name())
                // Images: public to read; any verified user may upload one (a profile photo).
                .antMatchers(HttpMethod.GET, "/api/images/*").permitAll()
                .antMatchers(HttpMethod.POST, "/api/images").hasRole(Role.STUDENT.name())
                // Favorites: a verified user's own; that the pair is theirs is the resource's @PreAuthorize.
                .antMatchers(HttpMethod.GET, "/api/favorites/*").hasRole(Role.STUDENT.name())
                .antMatchers(HttpMethod.PUT, "/api/favorites/*").hasRole(Role.STUDENT.name())
                .antMatchers(HttpMethod.DELETE, "/api/favorites/*").hasRole(Role.STUDENT.name())
                // The default is closed: whatever no rule covers (including a trailing slash) is rejected.
                .antMatchers(API_PATTERN).denyAll()
            // Enable CORS
            .and().cors()
            // Disable CSRF
            .and().csrf().disable()
            .addFilterBefore(jwtTokenFilter, BasicAuthenticationFilter.class)
            .addFilterBefore(tokenIssuingBasicFilter, BasicAuthenticationFilter.class);
    }
}
