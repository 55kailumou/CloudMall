package com.cloudmall.order.feign;

import com.cloudmall.common.dto.internal.AddressSnapshotDTO;
import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 用户微服务内部 Feign 调用客户端
 */
@FeignClient(name = "cloudmall-user")
public interface UserFeignClient {

    @GetMapping("/internal/user/address/{addressId}")
    Result<AddressSnapshotDTO> fetchAddressSnapshot(@PathVariable("addressId") Long addressId,
                                                    @RequestParam("userId") Long userId);
}
