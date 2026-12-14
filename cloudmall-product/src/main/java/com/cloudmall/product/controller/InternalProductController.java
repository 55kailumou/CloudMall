package com.cloudmall.product.controller;

import com.cloudmall.common.dto.internal.CategorySalesDTO;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.dto.internal.StockOperateRequest;
import com.cloudmall.common.result.Result;
import com.cloudmall.product.service.InventoryService;
import com.cloudmall.product.service.ProductService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 仅供微服务间 OpenFeign 调用的内部商品与库存接口（网关已隔离 /internal/**）
 */
@Hidden
@RestController
@RequestMapping("/internal/product")
@RequiredArgsConstructor
public class InternalProductController {

    private final ProductService productService;
    private final InventoryService inventoryService;

    @PostMapping("/batch")
    public Result<List<ProductSimpleDTO>> batch(@RequestBody(required = false) List<Long> productIds) {
        return Result.ok(productService.batchSimple(productIds));
    }

    @PostMapping("/stock/deduct")
    public Result<Void> deductStock(@RequestBody StockOperateRequest request) {
        inventoryService.deductStock(request);
        return Result.ok();
    }

    @PostMapping("/stock/rollback")
    public Result<Void> rollbackStock(@RequestBody StockOperateRequest request) {
        inventoryService.rollbackStock(request);
        return Result.ok();
    }

    @GetMapping("/stats/top")
    public Result<List<ProductSimpleDTO>> topSales(
            @RequestParam(value = "limit", defaultValue = "5") Integer limit) {
        int safeLimit = limit == null ? 5 : limit;
        return Result.ok(productService.topSales(safeLimit));
    }

    @GetMapping("/stats/category-sales")
    public Result<List<CategorySalesDTO>> categorySales() {
        return Result.ok(productService.categorySales());
    }
}
