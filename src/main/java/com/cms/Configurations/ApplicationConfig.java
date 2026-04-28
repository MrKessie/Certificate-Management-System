package com.cms.Configurations;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class ApplicationConfig {
    @Bean
    // Handles password Encoder.
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
