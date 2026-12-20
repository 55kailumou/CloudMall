package com.cloudmall.user.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.user.dto.ProfileUpdateRequest;
import com.cloudmall.user.service.UserService;
import com.cloudmall.user.vo.UserOverviewVO;
import com.cloudmall.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "CloudMall-Profile", description = "个人中心与跨服务概览")
@RestController
@RequestMapping("/api/user/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserService userService;

    @Operation(summary = "查询当前登录人资料")
    @GetMapping
    public Result<UserVO> currentProfile() {
        return Result.ok(userService.getProfile(currentUserId()));
    }

    @Operation(summary = "更新昵称手机号或登录密码")
    @OperationLog(module = "个人中心", action = "修改个人资料")
    @PutMapping
    public Result<UserVO> modifyProfile(@Valid @RequestBody ProfileUpdateRequest req) {
        return Result.ok(userService.updateProfile(currentUserId(), req));
    }

    @Operation(summary = "聚合订单与优惠券概览")
    @GetMapping("/overview")
    public Result<UserOverviewVO> dashboardOverview() {
        return Result.ok(userService.getUserOverview(currentUserId()));
    }

    private Long currentUserId() {
        Long uid = UserContext.getUserId();
        if (uid == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return uid;
    }
}
