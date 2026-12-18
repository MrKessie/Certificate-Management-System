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
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.util.matcher.RequestHeaderRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
        // The CSRF token is kept in the XSRF-TOKEN cookie; the React app (frontend/src/api/client.js) copies it
        // into the X-XSRF-TOKEN header of every request that changes data. Clearing the request attribute name turns off
        // deferred token loading, so the cookie is written on every page load.
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .authorizeHttpRequests(authorize -> authorize
                        // Public
                        .requestMatchers("/", "/login", "/error").permitAll()
                        .requestMatchers("/static/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/info/user-info").permitAll() // 204 when signed out

                        // Page URLs of the React app. They return only the app shell (no data), so anyone may load
                        // them: the app sends signed-out visitors to the sign-in page (and back afterwards) and
                        // users to their own dashboard. The data behind every page is protected by the rules below.
                        .requestMatchers(HttpMethod.GET, "/admin", "/admin/**", "/client", "/client/**").permitAll()

                        // Read-only setup lists that fill the dropdowns on the certificate pages
                        .requestMatchers(HttpMethod.GET,
                                "/certificate-management-system/programme/all/**",
                                "/certificate-management-system/department/all/**",
                                "/certificate-management-system/academic-year/all/**",
                                "/certificate-management-system/faculty/all/**").hasAnyRole(ADMIN, CLIENT)

                        // Admin only: user management, setup data, activity logs and every delete or edit
                        .requestMatchers("/register/**", "/certificate-management-system/**").hasRole(ADMIN)
                        .requestMatchers("/user-activity/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/**").hasRole(ADMIN)

                        // Shared by admins and clients: adding, issuing and verifying certificates
                        .requestMatchers("/certificate/**", "/certificate-issue/**", "/certificate-verify/**")
                            .hasAnyRole(ADMIN, CLIENT)
                        .requestMatchers("/info/**").authenticated()

                        // Anything not listed above is denied, so new endpoints must be added here deliberately
                        .anyRequest().denyAll()
                )
                // Certificate PDFs are printed through a hidden frame on the same site
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfHandler)
                )
                // The React app calls the API with fetch: answer it with status codes rather than login redirects
                .exceptionHandling(ex -> ex
                        .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), AJAX)
                        .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"), request -> true)
                )
                .formLogin(form -> form
                        .loginPage("/login") // Custom login page
                        .loginProcessingUrl("/perform_login")
                        .usernameParameter("userId") // Use userId instead of username
                        .passwordParameter("password") // Password remains the same
                        .permitAll()
                        .successHandler(roleBasedSuccessHandler())
                        .failureHandler(loginFailureHandler())
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")  // POST only, with the CSRF token
                        .logoutSuccessHandler(logoutSuccessHandler())
                        .invalidateHttpSession(true)  // Invalidate session
                        .deleteCookies("JSESSIONID")  // Delete session cookies
                        .permitAll()
                );

        return http.build();
    }

    /** Requests sent by the React app carry this header (see frontend/src/api/client.js). */
    private static final RequestMatcher AJAX = new RequestHeaderRequestMatcher("X-Requested-With", "XMLHttpRequest");

    private AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return new AuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                                Authentication authentication) throws IOException, ServletException {
                String target = null;
                for (GrantedAuthority grantedAuthority : authentication.getAuthorities()) {
                    if (grantedAuthority.getAuthority().equals("ROLE_ADMIN")) {
                        target = "/admin/dashboard";
                        break;
                    } else if (grantedAuthority.getAuthority().equals("ROLE_CLIENT")) {
                        target = "/client/dashboard";
                        break;
                    }
                }

                if (target == null) {
                    // A user without a known role has nowhere to go
                    request.getSession().invalidate();
                    if (AJAX.matches(request)) {
                        writeJson(response, HttpStatus.FORBIDDEN, "{\"message\":\"This account has no role.\"}");
                    } else {
                        response.sendRedirect("/login?error=true");
                    }
                    return;
                }

                if (AJAX.matches(request)) {
                    writeJson(response, HttpStatus.OK, "{\"redirect\":\"" + target + "\"}");
                } else {
                    response.sendRedirect(target);
                }
            }
        };
    }

    private AuthenticationFailureHandler loginFailureHandler() {
        return (request, response, exception) -> {
            if (AJAX.matches(request)) {
                writeJson(response, HttpStatus.UNAUTHORIZED, "{\"message\":\"Invalid user ID or password.\"}");
            } else {
                response.sendRedirect("/login?error=true");
            }
        };
    }

    private LogoutSuccessHandler logoutSuccessHandler() {
        return (request, response, authentication) -> {
            if (AJAX.matches(request)) {
                response.setStatus(HttpServletResponse.SC_NO_CONTENT);
            } else {
                response.sendRedirect("/login?logout");
            }
        };
    }

    private static void writeJson(HttpServletResponse response, HttpStatus status, String json) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(json);
    }


    @Autowired
    public void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(customUserDetailsService).passwordEncoder(passwordEncoder);
    }

}
