package com.cloudmall.order.controller;

import com.cloudmall.common.dto.internal.UserOrderOverviewDTO;
import com.cloudmall.common.result.Result;
import com.cloudmall.order.service.OrderService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 订单服务内部接口（仅供其他微服务 Feign 调用，网关已阻断外部访问）
 */
@Hidden
@RestController
@RequestMapping("/internal/order")
@RequiredArgsConstructor
public class InternalOrderController {

    private final OrderService orderService;

    @GetMapping("/user-overview")
    public Result<UserOrderOverviewDTO> userOverview(@RequestParam("userId") Long userId) {
        return Result.ok(orderService.getUserOverview(userId));
    }

    @GetMapping("/check-owner")
    public Result<Boolean> checkOwner(@RequestParam("orderNo") String orderNo,
                                      @RequestParam("userId") Long userId) {
        return Result.ok(orderService.checkOrderOwner(orderNo, userId));
    }

    @GetMapping("/stats/daily")
    public Result<Map<String, Object>> daily(@RequestParam(value = "date", required = false) String date) {
        return Result.ok(orderService.getDailyStats(date));
    }
}
