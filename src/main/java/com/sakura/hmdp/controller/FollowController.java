package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.dto.UserSummaryDTO;
import com.sakura.hmdp.service.FollowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Placeholder endpoints for follow operations.
 */
@Slf4j
@RestController
@RequestMapping("/api/follow")
@Tag(name = "关注管理", description = "用户关注相关接口，包括关注、取消关注、共同关注等")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @Operation(summary = "关注/取消关注用户", description = "关注或取消关注指定用户")
    @PutMapping("/{followUserId}/{follow}")
    public Result<Boolean> followUser(@Parameter(description = "关注的用户ID") @PathVariable("followUserId") Long followUserId,
                                   @Parameter(description = "true-关注，false-取消关注") @PathVariable("follow") Boolean follow) {
        log.info("followUser invoked, userId={}, follow={}", followUserId, follow);
        return Result.ok(followService.followUser(followUserId, follow));
    }

    @Operation(summary = "查询是否关注", description = "查询当前用户是否关注了指定用户")
    @GetMapping("/or/not/{followUserId}")
    public Result<Boolean> isFollowed(@Parameter(description = "关注的用户ID") @PathVariable("followUserId") Long followUserId) {
        log.info("isFollowed invoked, userId={}", followUserId);
        return Result.ok(followService.isFollowed(followUserId));
    }

    @Operation(summary = "查询共同关注", description = "查询当前用户与指定用户的共同关注列表")
    @GetMapping("/common/{userId}")
    public Result<List<UserSummaryDTO>> getCommonFollows(@Parameter(description = "用户ID") @PathVariable("userId") Long userId) {
        log.info("getCommonFollows invoked, userId={}", userId);
        return Result.ok(followService.getCommonFollows(userId));
    }

    
}
