package com.sakura.hmdp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Authentication related configurable properties.
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.auth")
public class AuthProperties {

    /**
     * HTTP header used to carry the login token.
     */
    private String tokenHeader = "Authorization";

    /**
     * Prefix placed before the token value (e.g. Bearer ).
     */
    private String tokenPrefix = "Bearer ";

    /**
     * Expiration time for login tokens in minutes.
     */
    private long tokenTtlMinutes = 30;
}
