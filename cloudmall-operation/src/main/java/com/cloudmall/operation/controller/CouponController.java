package com.cloudmall.operation.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.operation.service.CouponService;
import com.cloudmall.operation.vo.CouponRecordVO;
import com.cloudmall.operation.vo.CouponVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户端优惠券接口
 */
@Tag(name = "CloudMall-Coupon", description = "用户端优惠券领取与查询接口")
@RestController
@RequestMapping("/api/operation/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @Operation(summary = "可领取优惠券列表")
    @GetMapping("/available")
    public Result<List<CouponVO>> available() {
        return Result.ok(couponService.listAvailableCoupons(requireLogin()));
    }

    @Operation(summary = "领取优惠券")
    @PostMapping("/{couponId}/receive")
    @OperationLog(module = "优惠券", action = "领取优惠券")
    public Result<CouponRecordVO> receive(@PathVariable("couponId") Long couponId) {
        return Result.ok(couponService.receiveCoupon(requireLogin(), couponId));
    }

    @Operation(summary = "我的优惠券（status 0-未使用 1-已使用 2-已过期）")
    @GetMapping("/mine")
    public Result<List<CouponRecordVO>> mine(@RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(couponService.listMyCoupons(requireLogin(), status));
    }

    @Operation(summary = "我的可用优惠券数量")
    @GetMapping("/count")
    public Result<Long> count() {
        return Result.ok(couponService.getAvailableCouponCount(requireLogin()));
    }

    private Long requireLogin() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return userId;
    }
}
