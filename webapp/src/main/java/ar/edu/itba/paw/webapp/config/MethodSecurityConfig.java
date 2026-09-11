package ar.edu.itba.paw.webapp.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import ar.edu.itba.paw.webapp.auth.PawPermissionEvaluator;

/**
 * Wires PawPermissionEvaluator into {@code @PreAuthorize("hasPermission(...)")}.
 * Split from WebAuthConfig (URL-level rules) since this is method-level.
 */
@Configuration
@EnableMethodSecurity
public class MethodSecurityConfig {

    // static: method security infrastructure beans are created very early,
    // before regular @Component post-processing finishes.
    @Bean
    static MethodSecurityExpressionHandler methodSecurityExpressionHandler(
            @Autowired final PawPermissionEvaluator permissionEvaluator) {
        final DefaultMethodSecurityExpressionHandler handler = new DefaultMethodSecurityExpressionHandler();
        handler.setPermissionEvaluator(permissionEvaluator);
        return handler;
    }
}
