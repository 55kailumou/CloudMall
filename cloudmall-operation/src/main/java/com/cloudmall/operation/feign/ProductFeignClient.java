package com.cloudmall.operation.feign;

import com.cloudmall.common.dto.internal.CategorySalesDTO;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 商品微服务内部 Feign 调用客户端（大屏图表数据）
 */
@FeignClient(name = "cloudmall-product")
public interface ProductFeignClient {

    @GetMapping("/internal/product/stats/top")
    Result<List<ProductSimpleDTO>> fetchTopProducts(@RequestParam(value = "limit", defaultValue = "5") Integer limit);

    @GetMapping("/internal/product/stats/category-sales")
    Result<List<CategorySalesDTO>> fetchCategorySales();
}
