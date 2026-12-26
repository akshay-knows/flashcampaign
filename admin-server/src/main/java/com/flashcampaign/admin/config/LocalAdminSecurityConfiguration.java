package com.flashcampaign.admin.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Allows unauthenticated access to Spring Boot Admin only in the local profile.
 *
 * Keep the Admin Server bound to localhost during local development. Non-local
 * profiles use AdminSecurityConfiguration and require configured credentials.
 */
@Configuration(proxyBeanMethods = false)
@Profile("local")
public class LocalAdminSecurityConfiguration {

    @Bean
    public SecurityFilterChain localAdminSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable);

        return http.build();
    }
}
