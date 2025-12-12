package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.entity.Follow;

/**
 * Business abstraction for follow/unfollow related operations.
 */
public interface FollowService extends IService<Follow> {

    void followUser(Long userId, Boolean follow);

    void isFollowed(Long userId);

    void getCommonFollows(Long userId);
}
