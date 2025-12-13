package com.sakura.hmdp.interceptor;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.common.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Intercepts requests to ensure the user is logged in.
 * Relies on RefreshTokenInterceptor to populate UserContext.
 */
@Slf4j
@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 判断是否需要拦截（ThreadLocal中是否有用户）
        if (UserContext.get() == null) {
            // 没有，需要拦截，设置状态码
            writeUnauthorized(response);
            // 拦截
            return false;
        }
        // 有用户，则放行
        return true;
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Result<Void> result = Result.fail(401, "未登录或登录状态已失效");
        String body = String.format("{\"code\":%d,\"message\":\"%s\",\"success\":false,\"data\":null}",
                result.getCode(), result.getMessage());
        response.getWriter().write(body);
    }
}
