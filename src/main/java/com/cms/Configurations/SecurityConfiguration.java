package com.cms.Configurations;


import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.io.IOException;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    private static final String ADMIN = "ADMIN";
    private static final String CLIENT = "CLIENT";

    @Autowired
    CustomUserDetailsService customUserDetailsService;

    @Autowired
    PasswordEncoder passwordEncoder;


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // The CSRF token is kept in the XSRF-TOKEN cookie; static/scripts/security.js copies it into the
        // X-XSRF-TOKEN header of every fetch/XHR request. Clearing the request attribute name turns off
        // deferred token loading, so the cookie is written on every page load.
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .authorizeHttpRequests(authorize -> authorize
                        // Public
                        .requestMatchers("/login", "/error").permitAll()
                        .requestMatchers("/static/**").permitAll()

                        // Read-only setup lists that fill the dropdowns on the certificate pages
                        .requestMatchers(HttpMethod.GET,
                                "/certificate-management-system/programme/all/**",
                                "/certificate-management-system/department/all/**",
                                "/certificate-management-system/academic-year/all/**",
                                "/certificate-management-system/faculty/all/**").hasAnyRole(ADMIN, CLIENT)

                        // Admin only: user management, setup data, activity logs and every delete or edit
                        .requestMatchers("/admin/**", "/dashboard/**").hasRole(ADMIN)
                        .requestMatchers("/register/**", "/certificate-management-system/**").hasRole(ADMIN)
                        .requestMatchers("/user-activity/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/**").hasRole(ADMIN)

                        // Client dashboard
                        .requestMatchers("/client/**").hasRole(CLIENT)

                        // Shared by admins and clients: adding, issuing and verifying certificates
                        .requestMatchers("/certificate/**", "/certificate-issue/**", "/certificate-verify/**")
                            .hasAnyRole(ADMIN, CLIENT)
                        .requestMatchers("/info/**").authenticated()

                        // Anything not listed above is denied, so new endpoints must be added here deliberately
                        .anyRequest().denyAll()
                )
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfHandler)
                )
                .formLogin(form -> form
                        .loginPage("/login") // Custom login page
                        .loginProcessingUrl("/perform_login")
                        .usernameParameter("userId") // Use userId instead of username
                        .passwordParameter("password") // Password remains the same
                        .permitAll()
                        .successHandler(roleBasedSuccessHandler())
                        .failureUrl("/login?error=true") // Redirect to login page with error
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")  // POST only, with the CSRF token
                        .logoutSuccessUrl("/login?logout")  // Redirect to login page after logout
                        .invalidateHttpSession(true)  // Invalidate session
                        .deleteCookies("JSESSIONID")  // Delete session cookies
                        .permitAll()
                );

        return http.build();
    }

    private AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return new AuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                                Authentication authentication) throws IOException, ServletException {
                for (GrantedAuthority grantedAuthority : authentication.getAuthorities()) {
                    if (grantedAuthority.getAuthority().equals("ROLE_ADMIN")) {
                        response.sendRedirect("/admin/dashboard");
                        return;
                    } else if (grantedAuthority.getAuthority().equals("ROLE_CLIENT")) {
                        response.sendRedirect("/client/dashboard");
                        return;
                    }
                }
                // A user without a known role has nowhere to go
                response.sendRedirect("/login?error=true");
            }
        };
    }


    @Autowired
    public void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(customUserDetailsService).passwordEncoder(passwordEncoder);
    }

}
