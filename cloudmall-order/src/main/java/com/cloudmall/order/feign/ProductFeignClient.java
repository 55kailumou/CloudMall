package com.cloudmall.order.feign;

import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.dto.internal.StockOperateRequest;
import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 商品微服务内部 Feign 调用客户端
 */
@FeignClient(name = "cloudmall-product")
public interface ProductFeignClient {

    @PostMapping("/internal/product/batch")
    Result<List<ProductSimpleDTO>> batchGetProducts(@RequestBody List<Long> productIds);

    @PostMapping("/internal/product/stock/deduct")
    Result<Void> deductStock(@RequestBody StockOperateRequest request);

    @PostMapping("/internal/product/stock/rollback")
    Result<Void> rollbackStock(@RequestBody StockOperateRequest request);
}
