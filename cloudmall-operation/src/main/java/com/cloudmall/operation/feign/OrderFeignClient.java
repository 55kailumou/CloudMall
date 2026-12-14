package com.cloudmall.operation.feign;

import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * 订单微服务内部 Feign 调用客户端
 */
@FeignClient(name = "cloudmall-order")
public interface OrderFeignClient {

    @GetMapping("/internal/order/stats/daily")
    Result<Map<String, Object>> fetchDailyStats(@RequestParam("date") String date);
}
