package com.sakura.hmdp.interceptor;

import com.sakura.hmdp.common.UserContext;
import com.sakura.hmdp.config.AuthProperties;
import com.sakura.hmdp.constant.AuthConstants;
import com.sakura.hmdp.dto.LoginUserDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Interceptor that refreshes the login token if present, but does not block requests.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate stringRedisTemplate;
    private final AuthProperties authProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 获取请求头中的 token
        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            return true;
        }
        // 2. 基于 TOKEN 获取 redis 中的用户
        String redisKey = AuthConstants.LOGIN_TOKEN_KEY_PREFIX + token;
        Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(redisKey);
        // 3. 判断用户是否存在
        if (CollectionUtils.isEmpty(entries)) {
            return true;
        }
        // 4. 将查询到的 Hash 数据转为 LoginUserDTO 对象
        LoginUserDTO loginUser = mapToLoginUser(entries, token);
        // 5. 保存用户信息到 ThreadLocal
        UserContext.set(loginUser);
        // 6. 刷新 token 有效期
        stringRedisTemplate.expire(redisKey, Duration.ofMinutes(authProperties.getTokenTtlMinutes()));
        // 7. 放行
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 移除用户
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
}
