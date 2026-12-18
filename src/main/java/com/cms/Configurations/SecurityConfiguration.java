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

import com.cms.Model.User;
import com.cms.Service.LoginAttemptService;
import com.cms.Service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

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

    @Autowired
    LoginAttemptService loginAttemptService;

    @Autowired
    UserService userService;

    /** Session attribute holding a sign-in that still needs its two-factor code (see AccountController). */
    public static final String PENDING_2FA = "cms.pending2fa";

    /** Session attribute set while the signed-in user must change their password before doing anything else. */
    public static final String MUST_CHANGE_PASSWORD = "cms.mustChangePassword";

    /** Page URLs of the React app: they return only the app shell, so anyone may load them. */
    private static final String[] PAGE_URLS = {"/admin", "/admin/**", "/client", "/client/**",
            "/verify", "/verify/**", "/forgot-password", "/reset-password", "/change-password"};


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
                        .requestMatchers(HttpMethod.GET, PAGE_URLS).permitAll()
                        // Public certificate verification (rate-limited in the controller)
                        .requestMatchers(HttpMethod.GET, "/public/**").permitAll()
                        // Signed-out account actions: forgotten password, reset link, two-factor code
                        .requestMatchers(HttpMethod.POST, "/account/forgot-password", "/account/reset-password",
                                "/account/2fa/verify").permitAll()
                        .requestMatchers("/account/**").authenticated()

                        // Read-only setup lists that fill the dropdowns on the certificate pages
                        .requestMatchers(HttpMethod.GET,
                                "/certificate-management-system/programme/all/**",
                                "/certificate-management-system/department/all/**",
                                "/certificate-management-system/academic-year/all/**",
                                "/certificate-management-system/faculty/all/**").hasAnyRole(ADMIN, CLIENT)

                        // Admin only: user management, setup data, activity logs and every delete or edit
                        .requestMatchers("/register/**", "/certificate-management-system/**").hasRole(ADMIN)
                        .requestMatchers("/user-activity/**", "/reports/**", "/backups/**").hasRole(ADMIN)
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
                // Until a user with a temporary password has chosen their own, only account pages work
                .addFilterAfter(new MustChangePasswordFilter(), AnonymousAuthenticationFilter.class)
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

                loginAttemptService.recordSuccess(authentication.getName());
                User user = userService.findById(Integer.parseInt(authentication.getName()));

                if (user != null && user.isTwoFactorEnabled()) {
                    // The password was right, but the sign-in is not finished until the code is entered:
                    // take the authentication out of the session again and keep it aside for /account/2fa/verify.
                    SecurityContextHolder.clearContext();
                    new HttpSessionSecurityContextRepository()
                            .saveContext(SecurityContextHolder.createEmptyContext(), request, response);
                    HttpSession session = request.getSession();
                    session.setAttribute(PENDING_2FA, new PendingTwoFactor(authentication, target));
                    if (AJAX.matches(request)) {
                        writeJson(response, HttpStatus.OK, "{\"twoFactor\":true}");
                    } else {
                        response.sendRedirect("/login?2fa");
                    }
                    return;
                }
                finishSignIn(request, response, user, target);
            }
        };
    }

    /** Last step of a sign-in: note a pending password change and tell the browser where to go. */
    public static void finishSignIn(HttpServletRequest request, HttpServletResponse response, User user, String target)
            throws IOException {
        if (user != null && user.isMustChangePassword()) {
            request.getSession().setAttribute(MUST_CHANGE_PASSWORD, Boolean.TRUE);
            target = "/change-password";
        }
        if (AJAX.matches(request)) {
            writeJson(response, HttpStatus.OK, "{\"redirect\":\"" + target + "\"}");
        } else {
            response.sendRedirect(target);
        }
    }

    /** A sign-in waiting for its two-factor code. */
    public record PendingTwoFactor(Authentication authentication, String target) implements java.io.Serializable {
    }

    private AuthenticationFailureHandler loginFailureHandler() {
        return (request, response, exception) -> {
            String userId = request.getParameter("userId");
            String message = "Invalid user ID or password.";
            if (exception instanceof LockedException) {
                message = lockedMessage(loginAttemptService.minutesLocked(userId));
            } else if (loginAttemptService.recordFailure(userId)) {
                message = lockedMessage(loginAttemptService.getLockDuration().toMinutes());
            }
            if (AJAX.matches(request)) {
                writeJson(response, HttpStatus.UNAUTHORIZED, "{\"message\":\"" + message + "\"}");
            } else {
                response.sendRedirect("/login?error=true");
            }
        };
    }

    private static String lockedMessage(long minutes) {
        return "This account is locked after too many failed sign-ins. Try again in " + minutes
                + (minutes == 1 ? " minute" : " minutes") + ", or ask an administrator to unlock it.";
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

    static void writeJson(HttpServletResponse response, HttpStatus status, String json) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(json);
    }


    @Autowired
    public void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(customUserDetailsService).passwordEncoder(passwordEncoder);
    }

}
