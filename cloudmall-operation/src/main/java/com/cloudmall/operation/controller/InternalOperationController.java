package com.cloudmall.operation.controller;

import com.cloudmall.common.dto.internal.UserCouponOverviewDTO;
import com.cloudmall.common.result.Result;
import com.cloudmall.operation.service.CouponService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * 运营服务内部接口（仅供其他微服务 Feign 调用，网关已阻断外部访问）
 */
@Hidden
@RestController
@RequestMapping("/internal/operation")
@RequiredArgsConstructor
public class InternalOperationController {

    private final CouponService couponService;

    @GetMapping("/coupon/user-overview")
    public Result<UserCouponOverviewDTO> couponOverview(@RequestParam("userId") Long userId) {
        long availableCount = couponService.getAvailableCouponCount(userId);
        return Result.ok(new UserCouponOverviewDTO(availableCount));
    }

    @PostMapping("/coupon/use")
    public Result<BigDecimal> useCoupon(@RequestParam("recordId") Long recordId,
                                        @RequestParam("userId") Long userId,
                                        @RequestParam("orderNo") String orderNo,
                                        @RequestParam("orderAmount") BigDecimal orderAmount) {
        return Result.ok(couponService.useCoupon(recordId, userId, orderNo, orderAmount));
    }

    @PostMapping("/coupon/refund")
    public Result<Void> refundCoupon(@RequestParam("recordId") Long recordId,
                                     @RequestParam("orderNo") String orderNo) {
        couponService.refundCoupon(recordId, orderNo);
        return Result.ok();
    }
}
