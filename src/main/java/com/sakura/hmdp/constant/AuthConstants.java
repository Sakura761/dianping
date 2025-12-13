package com.sakura.hmdp.constant;

import java.time.Duration;
import java.util.regex.Pattern;

/**
 * Application-wide constants used by authentication components.
 */
public final class AuthConstants {

    private AuthConstants() {
    }

    public static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

    public static final String LOGIN_CODE_KEY_PREFIX = "login:code:";
    public static final String LOGIN_TOKEN_KEY_PREFIX = "login:token:";
    public static final String LOGIN_USER_TOKEN_KEY_PREFIX = "login:user:token:";

    public static final Duration LOGIN_CODE_TTL = Duration.ofMinutes(5);

    public static final Duration LOGIN_TOKEN_NULL_TTL = Duration.ofMinutes(2);
}
