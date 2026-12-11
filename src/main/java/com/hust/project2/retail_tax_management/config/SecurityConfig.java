package com.hust.project2.retail_tax_management.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Autowired
    private UserDetailsService userDetailsService;

    @Bean
    PasswordEncoder passwordEncoder() {
        return NoOpPasswordEncoder.getInstance();
    }

    @Bean
    AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {

        return configuration.getAuthenticationManager();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers("/login",
                                "/api/casso/webhook",
                                "/css/**",
                                "/js/**")
                        .permitAll()


                        // ADMIN toàn quyền
                        .requestMatchers(
                                "/products/**",
                                "/categories/**",
                                "/imports/**"
                        )
                        .hasRole("ADMIN")


                        // STAFF + ADMIN được xem dashboard
                        .requestMatchers("/dashboard")
                        .hasAnyRole("ADMIN","STAFF")


                        // chỉ ADMIN được hủy / xóa hóa đơn (phải đặt TRƯỚC quy tắc chung bên dưới)
                        .requestMatchers(
                                "/invoices/cancel/**",
                                "/invoices/delete-all")
                        .hasRole("ADMIN")

                        // STAFF + ADMIN xem / lập hóa đơn
                        .requestMatchers("/invoices/**")
                        .hasAnyRole("ADMIN","STAFF")

                        .requestMatchers("/audit")
                        .hasRole("ADMIN")


                        .anyRequest().authenticated()
                )

                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .permitAll())

                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())

                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}