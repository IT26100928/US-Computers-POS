
package com.uscomputers.pos.uscomputerspos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Track authenticated user sessions
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    // Clean up session registry when sessions expire
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http


                .authorizeHttpRequests(auth -> auth

                        // Public resources
                        .requestMatchers(
                                "/login",
                                "/css/**",
                                "/js/**",
                                "/images/**"
                        ).permitAll()

                        // Super Admin only
                        .requestMatchers(
                                "/users/**",
                                "/database-backup/**",
                                "/shop-settings/**"
                        ).hasRole("SUPER_ADMIN")

                        // Admin and Super Admin
                        .requestMatchers(
                                "/reports/**",
                                "/expenses/**",
                                "/suppliers/**",
                                "/purchases/**",
                                "/stock/**",
                                "/categories/**"
                        ).hasAnyRole("SUPER_ADMIN", "ADMIN")

                        // All three roles
                        // Sensitive operations are additionally protected
                        // by method-level @PreAuthorize annotations.
                        .requestMatchers(
                                "/products/**",
                                "/sales/**",
                                "/sales-returns/**",
                                "/cash-management/**"
                        ).hasAnyRole("SUPER_ADMIN", "ADMIN", "CASHIER")

                        // API permissions
                        .requestMatchers("/api/super-admin/**")
                        .hasRole("SUPER_ADMIN")

                        .requestMatchers("/api/admin/**")
                        .hasAnyRole("SUPER_ADMIN", "ADMIN")

                        .requestMatchers("/api/cashier/**")
                        .hasAnyRole("SUPER_ADMIN", "ADMIN", "CASHIER")

                        .anyRequest().authenticated()
                )



                .sessionManagement(session -> session
                        .maximumSessions(-1)
                        .expiredUrl("/login?expired")
                        .sessionRegistry(sessionRegistry())
                )

                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?error")
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )

                .exceptionHandling(exception -> exception
                        .accessDeniedPage("/access-denied")
                );

        return http.build();
    }
}
