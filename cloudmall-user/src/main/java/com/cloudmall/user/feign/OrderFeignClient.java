package com.cloudmall.user.feign;

import com.cloudmall.common.dto.internal.UserOrderOverviewDTO;
import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 订单微服务内部 Feign 调用客户端
 */
@FeignClient(name = "cloudmall-order")
public interface OrderFeignClient {

    @GetMapping("/internal/order/user-overview")
    Result<UserOrderOverviewDTO> getUserOverview(@RequestParam("userId") Long userId);

    @GetMapping("/internal/order/check-owner")
    Result<Boolean> checkOrderOwner(@RequestParam("orderNo") String orderNo, @RequestParam("userId") Long userId);
}
