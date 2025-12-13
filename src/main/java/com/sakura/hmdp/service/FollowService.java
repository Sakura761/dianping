package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.dto.UserSummaryDTO;
import com.sakura.hmdp.entity.Follow;

import java.util.List;

/**
 * Business abstraction for follow/unfollow related operations.
 */
public interface FollowService extends IService<Follow> {

    boolean followUser(Long userId, Boolean follow);

    boolean isFollowed(Long userId);

    List<UserSummaryDTO> getCommonFollows(Long userId);
}
