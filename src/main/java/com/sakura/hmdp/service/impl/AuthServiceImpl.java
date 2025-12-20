package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sakura.hmdp.config.AuthProperties;
import com.sakura.hmdp.constant.AuthConstants;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.entity.User;
import com.sakura.hmdp.entity.UserInfo;
import com.sakura.hmdp.mapper.UserInfoMapper;
import com.sakura.hmdp.mapper.UserMapper;
import com.sakura.hmdp.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

/**
 * Authentication service that handles email based login with verification codes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String LOGIN_CODE_KEY_PREFIX = AuthConstants.LOGIN_CODE_KEY_PREFIX;
    private static final String LOGIN_TOKEN_KEY_PREFIX = AuthConstants.LOGIN_TOKEN_KEY_PREFIX;

    private final JavaMailSender mailSender;
    private final StringRedisTemplate stringRedisTemplate;
    private final UserMapper userMapper;
    private final UserInfoMapper userInfoMapper;
    private final AuthProperties authProperties;
    private final PasswordEncoder passwordEncoder;

    @Value("${spring.mail.username:no-reply@localhost}")
    private String from;

    @Override
    public void sendEmailCode(String email) {
        validateEmail(email);
        String code = buildCode();
        saveCode(email, code);
        dispatchEmail(email, code);
        log.info("Sent email login code to {}", email);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginUserDTO loginWithEmailCode(String email, String code) {
        validateEmail(email);
        if (!StringUtils.hasText(code)) {
            throw new IllegalArgumentException("验证码不能为空");
        }
        String key = LOGIN_CODE_KEY_PREFIX + email.toLowerCase(Locale.ROOT);
        String cacheCode = stringRedisTemplate.opsForValue().get(key);
        if (!StringUtils.hasText(cacheCode)) {
            throw new IllegalArgumentException("验证码已过期或未发送");
        }
        if (!Objects.equals(cacheCode, code.trim())) {
            throw new IllegalArgumentException("验证码错误");
        }
        User user = findOrCreateUser(email);
        String token = cacheUserSession(user);
        stringRedisTemplate.delete(key);
        return buildLoginUserDTO(user, token);
    }

    @Override
    public LoginUserDTO loginWithPassword(String account, String password) {
        if (!StringUtils.hasText(account)) {
            throw new IllegalArgumentException("账号不能为空");
        }
        if (!StringUtils.hasText(password)) {
            throw new IllegalArgumentException("密码不能为空");
        }
        String normalizedAccount = account.trim();
        User user = findUserByAccount(normalizedAccount);
        if (user == null || !StringUtils.hasText(user.getPassword())
                || !passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("账号或密码错误");
        }
        String token = cacheUserSession(user);
        return buildLoginUserDTO(user, token);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginUserDTO registerWithEmail(String email, String password, String nickName) {
        validateEmail(email);
        if (!StringUtils.hasText(password)) {
            throw new IllegalArgumentException("密码不能为空");
        }
        User exists = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
        if (exists != null) {
            throw new IllegalArgumentException("该邮箱已注册");
        }
        User user = new User();
        user.setEmail(email);
        user.setNickName(StringUtils.hasText(nickName) ? nickName.trim() : "用户" + buildCode());
        user.setPassword(passwordEncoder.encode(password));
        user.setPhone(generateVirtualPhone());
        userMapper.insert(user);

        // 初始化 UserInfo
        UserInfo userInfo = new UserInfo();
        userInfo.setUserId(user.getId());
        userInfo.setCity("");
        userInfo.setIntroduce("");
        userInfo.setFans(0);
        userInfo.setFollowee(0);
        userInfo.setGender(0);
        userInfo.setBirthday(null);
        userInfo.setCredits(0);
        userInfo.setLevel(0);
        userInfoMapper.insert(userInfo);

        String token = cacheUserSession(user);
        return buildLoginUserDTO(user, token);
    }

    private void validateEmail(String email) {
        if (!StringUtils.hasText(email) || !AuthConstants.EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("邮箱格式不正确");
        }
    }

    private User findUserByAccount(String account) {
        if (!StringUtils.hasText(account)) {
            return null;
        }
        String value = account.trim();
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (AuthConstants.EMAIL_PATTERN.matcher(value).matches()) {
            wrapper.eq(User::getEmail, value);
        } else {
            wrapper.eq(User::getPhone, value);
        }
        return userMapper.selectOne(wrapper);
    }

    private String buildCode() {
        int value = ThreadLocalRandom.current().nextInt(100000, 1000000);
        return Integer.toString(value);
    }

    private void saveCode(String email, String code) {
        String key = LOGIN_CODE_KEY_PREFIX + email.toLowerCase(Locale.ROOT);
        stringRedisTemplate.opsForValue().set(key, code, AuthConstants.LOGIN_CODE_TTL);
    }

    private void dispatchEmail(String email, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("登录验证码");
        message.setText("您的验证码是：" + code + "，5分钟内有效。若非本人操作，请忽略。");
        mailSender.send(message);
    }

    private String cacheUserSession(User user) {
        removeExistingToken(user.getId());
        String token = UUID.randomUUID().toString().replace("-", "");
        String redisKey = LOGIN_TOKEN_KEY_PREFIX + token;
        Map<String, String> cache = new HashMap<>();
        cache.put("id", String.valueOf(user.getId()));
        cache.put("nickName", safeString(user.getNickName()));
        cache.put("icon", safeString(user.getIcon()));
        cache.put("email", safeString(user.getEmail()));
        stringRedisTemplate.opsForHash().putAll(redisKey, cache);
        Duration ttl = Duration.ofMinutes(authProperties.getTokenTtlMinutes());
        stringRedisTemplate.expire(redisKey, ttl);
        // stringRedisTemplate.opsForValue().set(
        //         AuthConstants.LOGIN_USER_TOKEN_KEY_PREFIX + user.getId(),
        //         token,
        //         ttl);
        return token;
    }

    private User findOrCreateUser(String email) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
        if (user != null) {
            return user;
        }
        User newUser = new User();
        newUser.setEmail(email);
        newUser.setNickName("用户" + buildCode());
        newUser.setPhone(generateVirtualPhone());
        userMapper.insert(newUser);

        // 初始化 UserInfo
        UserInfo userInfo = new UserInfo();
        userInfo.setUserId(newUser.getId());
        userInfo.setCity("");
        userInfo.setIntroduce("");
        userInfo.setFans(0);
        userInfo.setFollowee(0);
        userInfo.setGender(0);
        userInfo.setBirthday(null);
        userInfo.setCredits(0);
        userInfo.setLevel(0);
        userInfoMapper.insert(userInfo);

        return newUser;
    }

    private String generateVirtualPhone() {
        String phone;
        do {
            phone = Long.toString(ThreadLocalRandom.current().nextLong(10000000000L, 100000000000L));
        } while (existsPhone(phone));
        return phone;
    }

    private boolean existsPhone(String phone) {
        return userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getPhone, phone)) > 0;
    }

    private LoginUserDTO buildLoginUserDTO(User user, String token) {
        LoginUserDTO dto = new LoginUserDTO();
        dto.setId(user.getId());
        dto.setNickName(user.getNickName());
        dto.setIcon(user.getIcon());
        dto.setEmail(user.getEmail());
        dto.setToken(token);
        return dto;
    }

    private String safeString(String value) {
        return value == null ? "" : value;
    }

    private void removeExistingToken(Long userId) {
        if (userId == null) {
            return;
        }
        String userTokenKey = AuthConstants.LOGIN_USER_TOKEN_KEY_PREFIX + userId;
        String existingToken = stringRedisTemplate.opsForValue().get(userTokenKey);
        if (!StringUtils.hasText(existingToken)) {
            return;
        }
        stringRedisTemplate.delete(userTokenKey);
        stringRedisTemplate.delete(LOGIN_TOKEN_KEY_PREFIX + existingToken);
    }
}
