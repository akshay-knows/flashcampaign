package com.flashcampaign.admin.config;

import de.codecentric.boot.admin.server.config.AdminServerProperties;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration(proxyBeanMethods = false)
@Profile("!local")
public class AdminSecurityConfiguration {

    private final AdminServerProperties adminServer;
    private final SecurityProperties security;

    public AdminSecurityConfiguration(AdminServerProperties adminServer, SecurityProperties security) {
        this.adminServer = adminServer;
        this.security = security;
    }

    @Bean
    public SecurityFilterChain adminSecurityFilterChain(HttpSecurity http) throws Exception {
        SavedRequestAwareAuthenticationSuccessHandler successHandler =
                new SavedRequestAwareAuthenticationSuccessHandler();
        successHandler.setTargetUrlParameter("redirectTo");
        successHandler.setDefaultTargetUrl(adminServer.path("/"));

        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers(new AntPathRequestMatcher(adminServer.path("/assets/**"))).permitAll()
                .requestMatchers(new AntPathRequestMatcher(adminServer.path("/actuator/info"))).permitAll()
                .requestMatchers(new AntPathRequestMatcher(adminServer.path("/actuator/health"))).permitAll()
                .requestMatchers(new AntPathRequestMatcher(adminServer.path("/actuator/prometheus"))).permitAll()
                .requestMatchers(new AntPathRequestMatcher(adminServer.path("/login"))).permitAll()
                .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form
                    .loginPage(adminServer.path("/login"))
                    .successHandler(successHandler)
                    .permitAll())
            .logout(logout -> logout.logoutUrl(adminServer.path("/logout")))
            .httpBasic(Customizer.withDefaults());

        http.csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                .ignoringRequestMatchers(
                        new AntPathRequestMatcher(adminServer.path("/instances"), HttpMethod.POST.name()),
                        new AntPathRequestMatcher(adminServer.path("/instances/*"), HttpMethod.DELETE.name()),
                        new AntPathRequestMatcher(adminServer.path("/actuator/**"))));

        return http.build();
    }

    @Bean
    public InMemoryUserDetailsManager adminUserDetailsService(PasswordEncoder passwordEncoder) {
        var adminUser = User.withUsername(security.getUser().getName())
                .password(passwordEncoder.encode(security.getUser().getPassword()))
                .roles("ADMIN")
                .build();
        return new InMemoryUserDetailsManager(adminUser);
    }

    @Bean
    public PasswordEncoder adminPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
