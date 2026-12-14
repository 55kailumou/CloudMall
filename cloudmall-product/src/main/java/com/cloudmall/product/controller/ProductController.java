package com.cloudmall.product.controller;

import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.product.dto.ProductQuery;
import com.cloudmall.product.service.ProductService;
import com.cloudmall.product.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台商品分页检索与详情接口（网关 GET 放行）
 */
@Tag(name = "CloudMall-Product", description = "前台商品浏览与检索接口")
@RestController
@RequestMapping("/api/product/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "分页搜索上架商品（支持分类、关键词、价格区间与排序）")
    @GetMapping
    public Result<PageResult<ProductVO>> search(@ParameterObject ProductQuery query) {
        return Result.ok(productService.searchOnShelf(query));
    }

    @Operation(summary = "查询上架商品详情")
    @GetMapping("/{id}")
    public Result<ProductVO> detail(@PathVariable("id") Long id) {
        return Result.ok(productService.getOnShelfDetail(id));
    }
}
