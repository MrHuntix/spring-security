package com.oauth.security;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AccessTokenAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator;

import java.time.Instant;

import static sun.security.krb5.internal.crypto.KeyUsage.isValid;

public class MyClientCredentialsAuthenticationProvider
        implements AuthenticationProvider {

    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {

        OAuth2ClientAuthenticationToken clientAuth =
                (OAuth2ClientAuthenticationToken) authentication;

        String clientId = clientAuth.getClientId();
        String secret = clientAuth.getClientSecret();

        // 🔐 validate client however you want
        if (!isValid(clientId, secret)) {
            throw new BadCredentialsException("Invalid client");
        }

//        OAuth2TokenGenerator
        return new OAuth2AccessTokenAuthenticationToken(
                clientAuth.getRegisteredClient(),
                clientAuth,
                new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "clineyt", Instant.now(), Instant.now()));
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return OAuth2ClientAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private boolean isValid(String s1, String s2) {
        return true;
    }
}