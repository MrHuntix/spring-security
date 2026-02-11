package com.oauth.security.security;

import com.oauth.security.MyClientCredentialsAuthenticationProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;

public class SecConfig {
    @Bean
    @Order(1)
    SecurityFilterChain authServerSecurityFilterChain(HttpSecurity http) throws Exception {

        OAuth2AuthorizationServerConfigurer authorizationServer =
                new OAuth2AuthorizationServerConfigurer();

        RequestMatcher endpointsMatcher = authorizationServer.getEndpointsMatcher();

        http
                .securityMatcher(endpointsMatcher)
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .csrf(csrf -> csrf.ignoringRequestMatchers(endpointsMatcher))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                );

        // apply AS config
        http.with(authorizationServer, Customizer.withDefaults());


        /*
         * 🔴 IMPORTANT PART
         * Replace ALL token endpoint providers
         */
        authorizationServer
                .tokenEndpoint(token ->
                        token.authenticationProviders(providers -> {
                            providers.clear(); // remove Spring defaults
                            providers.add(new MyClientCredentialsAuthenticationProvider());
                        })
                );

        return http.build();

        //big table goes here
//        OAuth2AuthorizationService

    }


    /*
     * Fallback chain for everything else
     * (optional but recommended)
     */
    @Bean
    @Order(2)
    SecurityFilterChain defaultChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth.anyRequest().denyAll());
        return http.build();
    }
}
