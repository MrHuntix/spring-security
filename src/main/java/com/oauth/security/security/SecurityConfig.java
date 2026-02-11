package com.oauth.security.security;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.jaas.JaasAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.FormLoginConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests((requests)
                        -> requests.requestMatchers("/myAccount", "/myBalance", "/myCards", "/myLoans")
                                    .authenticated()
                        .requestMatchers("/notices", "/contact", "/error").permitAll());
        http.formLogin(FormLoginConfigurer::disable);
        http.authenticationProvider(new JaasAuthenticationProvider());
        http.oauth2Client(Customizer.withDefaults());
        http.httpBasic(withDefaults());
        return http.build();
    }

    @Bean
    UserDetailsService userDetailsService() {
        UserDetails user = User
                .withUsername("user")
                .password("{noop}user")
                .authorities("read")
                .build();

        UserDetails user2 = User
                .withUsername("user2")
                .password("{bcrypt}user")
                .authorities("read")
                .build();

        UserDetails admin = User
                .withUsername("admin")
                .password("$2a$12$reRDgq0IQ0y4vbunIIWygeLIbjn3keUTzaBUet4BO.yzfNDS0Eawi")
                .authorities("admin")
                .build();

        return new InMemoryUserDetailsManager(user, user2, admin);
    }
//
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

//    @Bean
//    public CommandLineRunner printProviders(AuthenticationManager authManager) {
//        return args -> {
//            System.out.println("🔍 AuthenticationManager class: " + authManager.getClass());
//            if (authManager instanceof ProviderManager pm) {
//                System.out.println("🔍 Providers in ProviderManager:");
//                pm.getProviders().forEach(p -> {
//                    System.out.println(" - " + p.getClass().getName());
//                });
//            } else {
//                System.out.println("⚠️ Not using ProviderManager");
//            }
//        };
//    }
}
