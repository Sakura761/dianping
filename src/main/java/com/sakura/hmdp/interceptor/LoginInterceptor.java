package com.sakura.hmdp.interceptor;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.common.UserContext;
import com.sakura.hmdp.config.AuthProperties;
import com.sakura.hmdp.constant.AuthConstants;
import com.sakura.hmdp.dto.LoginUserDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * Intercepts requests to ensure the user is logged in via token validation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate stringRedisTemplate;
    private final AuthProperties authProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
//        return true;
         String token = resolveToken(request);
         if (!StringUtils.hasText(token)) {
             writeUnauthorized(response);
             return false;
         }
         String redisKey = AuthConstants.LOGIN_TOKEN_KEY_PREFIX + token;
         Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(redisKey);
         if (CollectionUtils.isEmpty(entries)) {
             writeUnauthorized(response);
             return false;
         }
         LoginUserDTO loginUser = mapToLoginUser(entries, token);
         UserContext.set(loginUser);
         stringRedisTemplate.expire(redisKey, Duration.ofMinutes(authProperties.getTokenTtlMinutes()));
         return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String headerValue = request.getHeader(authProperties.getTokenHeader());
        if (!StringUtils.hasText(headerValue)) {
            headerValue = request.getParameter("token");
        }
        if (!StringUtils.hasText(headerValue)) {
            return null;
        }
        String prefix = authProperties.getTokenPrefix();
        if (StringUtils.hasText(prefix) && headerValue.startsWith(prefix)) {
            return headerValue.substring(prefix.length());
        }
        return headerValue;
    }

    private LoginUserDTO mapToLoginUser(Map<Object, Object> source, String token) {
        LoginUserDTO dto = new LoginUserDTO();
        dto.setToken(token);
        Object id = source.get("id");
        if (id != null) {
            dto.setId(Long.valueOf(id.toString()));
        }
        Object nickName = source.get("nickName");
        if (nickName != null) {
            dto.setNickName(nickName.toString());
        }
        Object icon = source.get("icon");
        if (icon != null) {
            dto.setIcon(icon.toString());
        }
        Object email = source.get("email");
        if (email != null) {
            dto.setEmail(email.toString());
        }
        return dto;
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
