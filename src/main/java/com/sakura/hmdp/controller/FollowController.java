package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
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

import com.sakura.hmdp.service.FollowService;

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
    @PutMapping("/{userId}/{follow}")
    public Result<Void> followUser(@Parameter(description = "用户ID") @PathVariable("userId") Long userId,
                                   @Parameter(description = "true-关注，false-取消关注") @PathVariable("follow") Boolean follow) {
        log.info("followUser invoked, userId={}, follow={}", userId, follow);
        return handleServiceCall(() -> followService.followUser(userId, follow), "关注操作失败，请稍后重试");
    }

    @Operation(summary = "查询是否关注", description = "查询当前用户是否关注了指定用户")
    @GetMapping("/or/not/{userId}")
    public Result<Void> isFollowed(@Parameter(description = "用户ID") @PathVariable("userId") Long userId) {
        log.info("isFollowed invoked, userId={}", userId);
        return handleServiceCall(() -> followService.isFollowed(userId), "查询关注状态失败，请稍后重试");
    }

    @Operation(summary = "查询共同关注", description = "查询当前用户与指定用户的共同关注列表")
    @GetMapping("/common/{userId}")
    public Result<Void> getCommonFollows(@Parameter(description = "用户ID") @PathVariable("userId") Long userId) {
        log.info("getCommonFollows invoked, userId={}", userId);
        return handleServiceCall(() -> followService.getCommonFollows(userId), "查询共同关注失败，请稍后重试");
    }

    private Result<Void> handleServiceCall(Runnable action, String failureMessage) {
        try {
            action.run();
            return Result.ok();
        } catch (UnsupportedOperationException ex) {
            log.warn("Follow service not implemented: {}", ex.getMessage());
            return Result.fail(501, ex.getMessage());
        } catch (Exception ex) {
            log.error(failureMessage, ex);
            return Result.fail(failureMessage);
        }
    }
}
