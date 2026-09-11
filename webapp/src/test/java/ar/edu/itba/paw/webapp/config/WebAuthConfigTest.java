package ar.edu.itba.paw.webapp.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.FilterChainProxy;

import ar.edu.itba.paw.services.ReservationService;
import ar.edu.itba.paw.services.RoleService;
import ar.edu.itba.paw.services.UserService;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises only the security filter chain (T2.1), against dummy endpoints:
 * no full MVC/persistence context, so it doesn't need a database.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = WebAuthConfigTest.TestConfig.class)
@WebAppConfiguration
@TestPropertySource(properties = "auth.rememberme=test-remember-me-key")
class WebAuthConfigTest {

    @Configuration
    @Import(WebAuthConfig.class)
    static class TestConfig {

        @Bean
        public UserDetailsService userDetailsService() {
            return username -> {
                throw new UsernameNotFoundException(username);
            };
        }

        // PawUserDetailsService is pulled in by WebAuthConfig's own
        // @ComponentScan; these two just satisfy its constructor, unused here.
        @Bean
        public UserService userService() {
            return org.mockito.Mockito.mock(UserService.class);
        }

        @Bean
        public RoleService roleService() {
            return org.mockito.Mockito.mock(RoleService.class);
        }

        // Pulled in too: PawPermissionEvaluator (@Component in the same
        // scanned package) needs it.
        @Bean
        public ReservationService reservationService() {
            return org.mockito.Mockito.mock(ReservationService.class);
        }

        @RestController
        static class DummyController {
            @GetMapping("/")
            public String home() { return "home"; }

            @GetMapping("/tutors/{id}")
            public String tutorDetail() { return "tutor-detail"; }

            @GetMapping("/profile")
            public String profile() { return "profile"; }
        }
    }

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private FilterChainProxy springSecurityFilterChain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .addFilter(new DelegatingFilterProxy(springSecurityFilterChain))
                .build();
    }

    @Test
    void homeIsReachableWithoutLoggingIn() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
    }

    @Test
    void tutorDetailIsReachableWithoutLoggingIn() throws Exception {
        mockMvc.perform(get("/tutors/1")).andExpect(status().isOk());
    }

    @Test
    void profileRedirectsToLoginWhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }
}
