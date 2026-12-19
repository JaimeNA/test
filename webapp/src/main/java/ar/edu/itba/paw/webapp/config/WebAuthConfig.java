package ar.edu.itba.paw.webapp.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.http.HttpMethod;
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
import ar.edu.itba.paw.webapp.auth.JwtService;
import ar.edu.itba.paw.webapp.auth.ApiAuthenticationEntryPoint;
import ar.edu.itba.paw.webapp.auth.ApiAccessDeniedHandler;
import ar.edu.itba.paw.webapp.auth.PawUserDetailsService;
import ar.edu.itba.paw.webapp.auth.BearerTokenFilter;
import ar.edu.itba.paw.webapp.auth.TokenIssuingBasicFilter;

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

    private final PawUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final ApiAuthenticationEntryPoint entryPoint;
    private final ApiAccessDeniedHandler accessDeniedHandler;

    @Autowired
    public WebAuthConfig(PawUserDetailsService userDetailsService,
                         JwtService jwtService,
                         ApiAuthenticationEntryPoint entryPoint,
                         ApiAccessDeniedHandler accessDeniedHandler) {
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.entryPoint = entryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    /**
     * Static on purpose: the services also inject this encoder, and a non-static @Bean here would
     * make this class a dependency of the services it depends on (circular reference).
     */
    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    protected void configure(AuthenticationManagerBuilder auth) {
        final DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        auth.authenticationProvider(provider);
    }

    /** SPA files (everything outside /api) skip the filter chain entirely. */
    @Override
    public void configure(WebSecurity web) {
        web.ignoring().requestMatchers(new NegatedRequestMatcher(new AntPathRequestMatcher(API_PATTERN)));
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            .csrf().disable() // safe only because tokens never travel in cookies
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            .exceptionHandling()
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            .and()
            // No httpBasic(): our own subclass takes its place in the chain.
            .addFilterAt(new TokenIssuingBasicFilter(authenticationManager(), entryPoint, jwtService),
                    BasicAuthenticationFilter.class)
            .addFilterBefore(new BearerTokenFilter(jwtService, userDetailsService, entryPoint),
                    BasicAuthenticationFilter.class)
            .authorizeRequests()
                // API root: public, and the request where the SPA sends its Basic credentials.
                .antMatchers(HttpMethod.GET, API_ROOT).permitAll()
                // EXAMPLES: replace with one explicit rule per endpoint and verb of your contract.
                .antMatchers(HttpMethod.POST, "/api/users").permitAll()
                .antMatchers(HttpMethod.GET, "/api/tutors", "/api/tutors/*").permitAll()
                .antMatchers(HttpMethod.DELETE, "/api/tutors/*").hasRole(Role.ADMIN.name())
                // The default is closed: whatever no rule covers (including a trailing slash) is rejected.
                .antMatchers(API_PATTERN).denyAll();
    }
}
