package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.dto.EmailLoginRequest;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.dto.PasswordLoginRequest;
import com.sakura.hmdp.dto.RegisterEmailRequest;
import com.sakura.hmdp.dto.SendEmailCodeRequest;
import com.sakura.hmdp.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for email based authentication.
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "认证管理", description = "用户认证相关接口，包括发送验证码和登录")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "发送邮箱验证码", description = "向指定邮箱发送登录验证码，验证码有效期5分钟")
    @PostMapping("/code/email")
    public Result<Void> sendEmailCode(@Valid @RequestBody SendEmailCodeRequest request) {
        try {
            authService.sendEmailCode(request.getEmail());
            return Result.ok(null, "验证码发送成功");
        } catch (IllegalArgumentException ex) {
            return Result.fail(400, ex.getMessage());
        } catch (Exception ex) {
            log.error("Failed to send verification email", ex);
            return Result.fail("验证码发送失败，请稍后重试");
        }
    }

    @Operation(summary = "邮箱验证码登录", description = "使用邮箱和验证码进行登录，登录成功返回用户信息和 Token")
    @PostMapping("/login/email")
    public Result<LoginUserDTO> login(@Valid @RequestBody EmailLoginRequest request) {
        try {
            LoginUserDTO loginUser = authService.loginWithEmailCode(request.getEmail(), request.getCode());
            return Result.ok(loginUser, "登录成功");
        } catch (IllegalArgumentException ex) {
            return Result.fail(400, ex.getMessage());
        } catch (Exception ex) {
            log.error("Login by email failed", ex);
            return Result.fail("登录失败，请稍后重试");
        }
    }

    @Operation(summary = "账号密码登录", description = "使用账号（邮箱或手机号）和密码进行登录")
    @PostMapping("/login/password")
    public Result<LoginUserDTO> loginWithPassword(@Valid @RequestBody PasswordLoginRequest request) {
        try {
            LoginUserDTO loginUser = authService.loginWithPassword(request.getAccount(), request.getPassword());
            return Result.ok(loginUser, "登录成功");
        } catch (IllegalArgumentException ex) {
            return Result.fail(400, ex.getMessage());
        } catch (Exception ex) {
            log.error("Login by password failed", ex);
            return Result.fail("登录失败，请稍后重试");
        }
    }

    @Operation(summary = "邮箱注册", description = "使用邮箱和密码注册账号")
    @PostMapping("/register/email")
    public Result<LoginUserDTO> registerWithEmail(@Valid @RequestBody RegisterEmailRequest request) {
        try {
            LoginUserDTO loginUser = authService.registerWithEmail(request.getEmail(), request.getPassword(), request.getNickName());
            return Result.ok(loginUser, "注册成功");
        } catch (IllegalArgumentException ex) {
            return Result.fail(400, ex.getMessage());
        } catch (Exception ex) {
            log.error("Register by email failed", ex);
            return Result.fail("注册失败，请稍后重试");
        }
    }
}
