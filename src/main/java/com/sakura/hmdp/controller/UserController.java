package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.dto.UserSummaryDTO;
import com.sakura.hmdp.entity.UserInfo;
import com.sakura.hmdp.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Placeholder endpoints for user related APIs.
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
@Tag(name = "用户管理", description = "用户相关接口，包括查询用户信息、退出登录等")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "查询用户详情", description = "根据ID查询用户详细信息")
    @GetMapping("/info/{id}")
    public Result<UserInfo> getUserInfo(@Parameter(description = "用户ID") @PathVariable("id") Long id) {
        log.info("getUserInfo invoked, userId={}", id);
        UserInfo info = userService.getUserInfo(id);
        if (info == null) {
            return Result.fail(404, "用户详情不存在");
        }
        return Result.ok(info);
    }

    @Operation(summary = "查询用户基本信息", description = "根据ID查询用户基本信息")
    @GetMapping("/{id}")
    public Result<UserSummaryDTO> getUserById(@Parameter(description = "用户ID") @PathVariable("id") Long id) {
        log.info("getUserById invoked, userId={}", id);
        UserSummaryDTO user = userService.getUserById(id);
        if (user == null) {
            return Result.fail(404, "用户不存在");
        }
        return Result.ok(user);
    }

    @Operation(summary = "获取当前登录用户", description = "获取当前登录用户的信息")
    @GetMapping("/me")
    public Result<LoginUserDTO> getLoginUser() {
        log.info("getLoginUser invoked");
        return Result.ok(userService.getLoginUser());
    }

    @Operation(summary = "退出登录", description = "退出当前用户登录")
    @PostMapping("/logout")
    public Result<Void> logout() {
        log.info("logout invoked");
        userService.logout();
        return Result.ok();
    }

    @PostMapping("/sign")
    public Result<Void> sign() {
        userService.sign();
        return Result.ok();
    }
    @GetMapping("/sign/count")
    public Result<Integer> signCount(){
        return Result.ok(userService.signCount());
    }
}
