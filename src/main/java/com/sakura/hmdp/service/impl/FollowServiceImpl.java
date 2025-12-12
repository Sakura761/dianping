package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.entity.Follow;
import com.sakura.hmdp.mapper.FollowMapper;
import com.sakura.hmdp.service.FollowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Default placeholder implementation for follow operations.
 */
@Slf4j
@Service
public class FollowServiceImpl extends ServiceImpl<FollowMapper, Follow> implements FollowService {

    @Override
    public void followUser(Long userId, Boolean follow) {
        log.debug("followUser not implemented, userId={}, follow={}", userId, follow);
        throw new UnsupportedOperationException("关注/取关功能暂未实现");
    }

    @Override
    public void isFollowed(Long userId) {
        log.debug("isFollowed not implemented, userId={}", userId);
        throw new UnsupportedOperationException("查询关注状态功能暂未实现");
    }

    @Override
    public void getCommonFollows(Long userId) {
        log.debug("getCommonFollows not implemented, userId={}", userId);
        throw new UnsupportedOperationException("查询共同关注功能暂未实现");
    }
}
