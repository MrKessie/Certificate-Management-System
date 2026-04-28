package com.cms.Configurations;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;
import java.util.Collection;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Autowired
    CustomUserDetailsService customUserDetailsService;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Bean
    // Handles security Filter Chain.
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/login", "/register", "/register/user", "/").permitAll() 
                        .requestMatchers("/static/styles/**", "/static/scripts/**", "/static/images/**").permitAll() 
                        .requestMatchers("/admin/**").hasRole("ADMIN") 
                        .requestMatchers("/client/**").hasRole("CLIENT") 
                        .anyRequest().authenticated() 
                )
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form
                        .loginPage("/login") 
                        .loginProcessingUrl("/perform_login")
                        .usernameParameter("userId") 
                        .passwordParameter("password") 
                        .permitAll()
                        .successHandler(new AuthenticationSuccessHandler() {
                                            @Override
                                            public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                                                                Authentication authentication) throws IOException, ServletException {
                                                Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
                                                for (GrantedAuthority grantedAuthority : authorities) {
                                                    if (grantedAuthority.getAuthority().equals("ROLE_ADMIN")) {
                                                        response.sendRedirect("/admin/dashboard");
                                                        return;
                                                    } else if (grantedAuthority.getAuthority().equals("ROLE_CLIENT")) {
                                                        response.sendRedirect("/client/dashboard");
                                                        return;
                                                    }
                                                }
                                            }
                        })
                        .failureUrl("/login?error=true") 
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")  
                        .logoutSuccessUrl("/login?logout")  
                        .invalidateHttpSession(true)  
                        .deleteCookies("JSESSIONID")  
                        .permitAll()
                );

        return http.build();
    }

    @Autowired
    // Handles configure.
    public void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(customUserDetailsService).passwordEncoder(passwordEncoder);
    }

}
