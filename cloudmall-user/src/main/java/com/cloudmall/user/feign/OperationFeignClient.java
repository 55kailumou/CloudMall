package com.cloudmall.user.feign;

import com.cloudmall.common.dto.internal.UserCouponOverviewDTO;
import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 营销运营微服务内部 Feign 调用客户端
 */
@FeignClient(name = "cloudmall-operation")
public interface OperationFeignClient {

    @GetMapping("/internal/operation/coupon/user-overview")
    Result<UserCouponOverviewDTO> getUserCouponOverview(@RequestParam("userId") Long userId);
}
