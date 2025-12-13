package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.common.UserContext;
import com.sakura.hmdp.constant.AuthConstants;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.dto.UserSummaryDTO;
import com.sakura.hmdp.entity.User;
import com.sakura.hmdp.entity.UserInfo;
import com.sakura.hmdp.exception.BusinessException;
import com.sakura.hmdp.mapper.UserInfoMapper;
import com.sakura.hmdp.mapper.UserMapper;
import com.sakura.hmdp.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.BitFieldSubCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import com.sakura.hmdp.constant.CacheConstants;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private static final String USER_SIGN_KEY = CacheConstants.USER_SIGN_KEY_PREFIX;
    private final UserInfoMapper userInfoMapper;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public UserInfo getUserInfo(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        UserInfo userInfo = userInfoMapper.selectById(userId);
        if (userInfo == null) {
            // 如果没有详情，但用户存在，则创建一个默认的详情
            User user = getById(userId);
            if (user == null) {
                return null;
            }
            userInfo = new UserInfo();
            userInfo.setUserId(userId);
            userInfo.setCity("");
            userInfo.setIntroduce("");
            userInfo.setFans(0);
            userInfo.setFollowee(0);
            userInfo.setGender(0);
            userInfo.setCredits(0);
            userInfo.setLevel(0);
            userInfoMapper.insert(userInfo);
        }
        return userInfo;
    }

    @Override
    public UserSummaryDTO getUserById(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        User user = getById(userId);
        if (user == null) {
            return null;
        }
        UserSummaryDTO dto = new UserSummaryDTO();
        dto.setId(user.getId());
        dto.setNickName(user.getNickName());
        dto.setIcon(user.getIcon());
        dto.setEmail(user.getEmail());
        return dto;
    }

    @Override
    public LoginUserDTO getLoginUser() {
        LoginUserDTO loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录状态已失效");
        }
        return loginUser;
    }

    @Override
    public void logout() {
        LoginUserDTO loginUser = getLoginUser();
        String token = loginUser.getToken();
        if (!StringUtils.hasText(token)) {
            log.debug("No token attached to loginUser, skipping logout");
            return;
        }
        String redisKey = AuthConstants.LOGIN_TOKEN_KEY_PREFIX + token;
        String userTokenKey = AuthConstants.LOGIN_USER_TOKEN_KEY_PREFIX + loginUser.getId();
        try {
            stringRedisTemplate.delete(redisKey);
            String cachedToken = stringRedisTemplate.opsForValue().get(userTokenKey);
            if (Objects.equals(cachedToken, token)) {
                stringRedisTemplate.delete(userTokenKey);
            }
        } catch (DataAccessException ex) {
            log.warn("Failed to delete login token {} due to {}", token, ex.getMessage());
        }
        UserContext.clear();
    }
    @Override
    public void sign() {
        // 1.获取当前登录用户
        Long userId = UserContext.get().getId();
        // 2.获取日期
        LocalDateTime now = LocalDateTime.now();
        // 3.拼接key
        String keySuffix = now.format(DateTimeFormatter.ofPattern(":yyyyMM"));
        String key = USER_SIGN_KEY + userId + keySuffix;
        // 4.获取今天是本月的第几天
        int dayOfMonth = now.getDayOfMonth();
        // 5.写入Redis SET BIT key offset 1
        stringRedisTemplate.opsForValue().setBit(key, dayOfMonth - 1, true);
    }
    @Override
    public int signCount() {
        // 1.获取当前登录用户
        Long userId = UserContext.get().getId();
        // 2.获取日期
        LocalDateTime now = LocalDateTime.now();
        // 3.拼接key
        String keySuffix = now.format(DateTimeFormatter.ofPattern(":yyyyMM"));
        String key = USER_SIGN_KEY + userId + keySuffix;
        // 4.获取今天是本月的第几天
        int dayOfMonth = now.getDayOfMonth();
        // 5.获取本月截止今天为止的所有的签到记录，返回的是一个十进制的数字 BITFIELD sign:5:202203 GET u14 0
        List<Long> result = stringRedisTemplate.opsForValue().bitField(
                key,
                BitFieldSubCommands.create()
                        .get(BitFieldSubCommands.BitFieldType.unsigned(dayOfMonth)).valueAt(0)
        );
        if (result == null || result.isEmpty()) {
            // 没有任何签到结果
            return 0;
        }
        Long num = result.getFirst();
        if (num == null || num == 0) {
            return 0;
        }
        // 6.循环遍历
        int count = 0;
        // 如果为0，说明未签到，结束
        // 如果不为0，说明已签到，计数器+1
        while ((num & 1) != 0) {
            // 6.1.让这个数字与1做与运算，得到数字的最后一个bit位  // 判断这个bit位是否为0
            count++;
            // 把数字右移一位，抛弃最后一个bit位，继续下一个bit位
            num >>>= 1;
        }
        return count;
    }
}
