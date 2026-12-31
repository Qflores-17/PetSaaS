package com.petsaas.backend.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        String[] frontDesk = {"/api/customers/**", "/api/pets/**", "/api/appointments/**"};
        String[] clinical = {"/api/medical-notes/**", "/api/vaccinations/**", "/api/exam-records/**"};

        return http
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                .requestMatchers(HttpMethod.GET, frontDesk)
                    .hasAnyRole("RECEPTIONIST", "VETERINARIAN", "ADMIN")
                .requestMatchers(HttpMethod.POST, frontDesk)
                    .hasAnyRole("RECEPTIONIST", "ADMIN")
                .requestMatchers(HttpMethod.PUT, frontDesk)
                    .hasAnyRole("RECEPTIONIST", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, frontDesk).hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, clinical).hasRole("VETERINARIAN")
                .requestMatchers(HttpMethod.POST, clinical).hasRole("VETERINARIAN")
                .requestMatchers(HttpMethod.PUT, clinical).hasRole("VETERINARIAN")
                .requestMatchers(HttpMethod.GET, "/api/exam-templates/**")
                    .hasAnyRole("VETERINARIAN", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/exam-templates/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/exam-templates/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/exam-templates/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .httpBasic(Customizer.withDefaults())
            .build();
    }
}
