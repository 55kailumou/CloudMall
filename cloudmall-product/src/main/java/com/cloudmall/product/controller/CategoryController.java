package com.cloudmall.product.controller;

import com.cloudmall.common.result.Result;
import com.cloudmall.product.service.CategoryService;
import com.cloudmall.product.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台商品分类展示接口（网关 GET 放行）
 */
@Tag(name = "CloudMall-Category", description = "前台商品分类接口")
@RestController
@RequestMapping("/api/product/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "获取全部启用的商品分类")
    @GetMapping
    public Result<List<CategoryVO>> listEnabled() {
        return Result.ok(categoryService.listEnabled());
    }
}
