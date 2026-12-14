package com.cloudmall.operation.feign;

import com.cloudmall.common.dto.internal.DailyUserStatsDTO;
import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 用户微服务内部 Feign 调用客户端
 */
@FeignClient(name = "cloudmall-user")
public interface UserFeignClient {

    @GetMapping("/internal/user/stats/daily-new")
    Result<DailyUserStatsDTO> fetchDailyNewUsers(@RequestParam("date") String date);
}
