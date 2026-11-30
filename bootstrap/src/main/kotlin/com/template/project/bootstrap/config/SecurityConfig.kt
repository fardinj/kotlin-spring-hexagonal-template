package com.template.project.bootstrap.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                // Template default: open API & health endpoints for local/E2E verification.
                // Replace with JWT / OAuth2 Resource Server rules before production deployment.
                auth.requestMatchers("/actuator/health/**", "/actuator/info", "/api/v1/**").permitAll()
                auth.anyRequest().authenticated()
            }
            .build()
}
