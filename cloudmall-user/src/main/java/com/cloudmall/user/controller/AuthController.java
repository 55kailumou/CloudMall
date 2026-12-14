package com.cloudmall.user.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.result.Result;
import com.cloudmall.user.dto.LoginRequest;
import com.cloudmall.user.dto.RegisterRequest;
import com.cloudmall.user.service.UserService;
import com.cloudmall.user.vo.LoginVO;
import com.cloudmall.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "CloudMall-Auth", description = "注册与登录接口")
@RestController
@RequestMapping("/api/user/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @Operation(summary = "买家注册账号")
    @OperationLog(module = "用户认证", action = "注册账号")
    @PostMapping("/register")
    public Result<UserVO> registerAccount(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(userService.register(req));
    }

    @Operation(summary = "账号密码登录")
    @OperationLog(module = "用户认证", action = "账号登录")
    @PostMapping("/login")
    public Result<LoginVO> signIn(@Valid @RequestBody LoginRequest req) {
        return Result.ok(userService.login(req));
    }
}
