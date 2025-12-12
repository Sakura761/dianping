package com.sakura.hmdp.common;

import com.sakura.hmdp.dto.LoginUserDTO;

/**
 * ThreadLocal holder for request scoped login user information.
 */
public final class UserContext {

    private static final ThreadLocal<LoginUserDTO> USER_HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUserDTO user) {
        USER_HOLDER.set(user);
    }

    public static LoginUserDTO get() {
        return USER_HOLDER.get();
    }

    public static void clear() {
        USER_HOLDER.remove();
    }
}
