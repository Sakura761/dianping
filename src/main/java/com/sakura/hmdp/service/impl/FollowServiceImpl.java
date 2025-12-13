package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.common.UserContext;
import com.sakura.hmdp.dto.UserSummaryDTO;
import com.sakura.hmdp.entity.Follow;
import com.sakura.hmdp.mapper.FollowMapper;
import com.sakura.hmdp.service.FollowService;
import com.sakura.hmdp.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Default placeholder implementation for follow operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FollowServiceImpl extends ServiceImpl<FollowMapper, Follow> implements FollowService {

    private final StringRedisTemplate stringRedisTemplate;
    private final UserService userService;

    @Override
    public boolean followUser(Long followUserId, Boolean follow) {
        //获取登录用户ID
        Long userId = UserContext.get().getId();
        if (userId == null || follow == null) {
            throw new IllegalArgumentException("用户ID和关注操作不能为空");
        }
        //1.判断关注还是取消关注
        String key = "follows:" + userId;
        if (follow) { //关注
            Follow followEntity = new Follow();
            followEntity.setUserId(userId);
            followEntity.setFollowUserId(followUserId);
            boolean isSuccess = save(followEntity);
            if (isSuccess) {
                // 把关注用户的id，放入redis的set集合 sadd userId followerUserId
                // 只有当 Key 存在时才更新，避免缓存不一致（如果 Key 不存在，说明缓存已过期或未加载，下次读取时会从 DB 加载完整数据）
                if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(key))) {
                    stringRedisTemplate.opsForSet().add(key, followUserId.toString());
                }
            }
        } else { //取消关注
            boolean isSuccess = remove(new LambdaQueryWrapper<Follow>()
                    .eq(Follow::getUserId, userId)
                    .eq(Follow::getFollowUserId, followUserId));
            if (isSuccess) {
                // 把关注用户的id从Redis集合中移除
                if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(key))) {
                    stringRedisTemplate.opsForSet().remove(key, followUserId.toString());
                }
            }
        }
        return true;
    }

    @Override
    public boolean isFollowed(Long followUserId) {
        Long userId = UserContext.get().getId();
        Long count = lambdaQuery()
                .eq(Follow::getUserId, userId)
                .eq(Follow::getFollowUserId, followUserId)
                .count();
        boolean isFollowed = count != null && count > 0;
        return isFollowed;
        
    }

    @Override
    public List<UserSummaryDTO> getCommonFollows(Long userId) {
        // 1.获取当前用户
        Long currentUserId = UserContext.get().getId();
        // 2.求交集
        String key1 = "follows:" + currentUserId;
        String key2 = "follows:" + userId;

        // 检查并加载缓存
        checkAndLoadCache(currentUserId, key1);
        checkAndLoadCache(userId, key2);

        Set<String> intersect = stringRedisTemplate.opsForSet().intersect(key1, key2);
        if (intersect == null || intersect.isEmpty()) {
            // 无交集
            return Collections.emptyList();
        }
        // 3.解析id集合
        List<Long> ids = intersect.stream().map(Long::valueOf).collect(Collectors.toList());
        // 4.查询用户
        List<UserSummaryDTO> users = userService.listByIds(ids)
                .stream()
                .map(user -> {
                    UserSummaryDTO dto = new UserSummaryDTO();
                    dto.setId(user.getId());
                    dto.setNickName(user.getNickName());
                    dto.setIcon(user.getIcon());
                    return dto;
                }).collect(Collectors.toList());
        return users;
    }

    private void checkAndLoadCache(Long userId, String key) {
        // 如果 Key 不存在，则从数据库加载
        if (Boolean.FALSE.equals(stringRedisTemplate.hasKey(key))) {
            List<Follow> follows = query().eq("user_id", userId).list();
            if (follows != null && !follows.isEmpty()) {
                List<String> ids = follows.stream()
                        .map(f -> f.getFollowUserId().toString())
                        .collect(Collectors.toList());
                stringRedisTemplate.opsForSet().add(key, ids.toArray(new String[0]));
                stringRedisTemplate.expire(key, Duration.ofMinutes(30));
            }
        } else {
            // 如果存在，续期
            stringRedisTemplate.expire(key, Duration.ofMinutes(30));
        }
    }
}
