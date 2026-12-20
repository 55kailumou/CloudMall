package com.cloudmall.product.feign;

import com.cloudmall.common.dto.internal.UserSimpleDTO;
import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

/**
 * 用户微服务内部 Feign 调用客户端
 */
@FeignClient(name = "cloudmall-user")
public interface UserFeignClient {

    @PostMapping("/internal/user/batch-simple")
    Result<Map<Long, UserSimpleDTO>> batchSimple(@RequestBody List<Long> userIds);
}
