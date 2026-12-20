package com.cloudmall.order.feign;

import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

/**
 * 营销运营微服务内部 Feign 调用客户端（优惠券核销与返还）
 */
@FeignClient(name = "cloudmall-operation")
public interface OperationFeignClient {

    @PostMapping("/internal/operation/coupon/use")
    Result<BigDecimal> useCoupon(@RequestParam("recordId") Long recordId,
                                 @RequestParam("userId") Long userId,
                                 @RequestParam("orderNo") String orderNo,
                                 @RequestParam("orderAmount") BigDecimal orderAmount);

    @PostMapping("/internal/operation/coupon/refund")
    Result<Void> refundCoupon(@RequestParam("recordId") Long recordId,
                              @RequestParam("orderNo") String orderNo);
}
