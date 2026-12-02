package com.example.petsuniverse.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/", "/login", "/registro", "/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/login", "/registro").permitAll()
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/img/**", "/webjars/**", "/favicon.ico").permitAll()
                        .anyRequest().permitAll())
                // CSRF sigue habilitado; los formularios tradicionales envían _csrf.
                .build();
    }
}
