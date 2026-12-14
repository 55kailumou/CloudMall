package com.cloudmall.product.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.annotation.RequireAdmin;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.product.dto.CategorySaveRequest;
import com.cloudmall.product.dto.CategoryStatusUpdateRequest;
import com.cloudmall.product.dto.ProductQuery;
import com.cloudmall.product.dto.ProductSaveRequest;
import com.cloudmall.product.dto.ProductStatusUpdateRequest;
import com.cloudmall.product.service.CategoryService;
import com.cloudmall.product.service.ProductService;
import com.cloudmall.product.vo.CategoryVO;
import com.cloudmall.product.vo.ProductAdminVO;
import com.cloudmall.product.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理员商品与分类后台接口（仅 ADMIN 可访问）
 */
@Tag(name = "CloudMall-Admin-Product", description = "管理员商品与分类后台")
@RequireAdmin
@RestController
@RequestMapping("/api/product/admin")
@RequiredArgsConstructor
public class AdminProductController {

    private final CategoryService categoryService;
    private final ProductService productService;

    @Operation(summary = "后台查询全部商品分类")
    @GetMapping("/categories")
    public Result<List<CategoryVO>> listCategories() {
        return Result.ok(categoryService.listAll());
    }

    @Operation(summary = "后台新增商品分类")
    @OperationLog(module = "后台分类管理", action = "新增分类")
    @PostMapping("/categories")
    public Result<CategoryVO> createCategory(@Valid @RequestBody CategorySaveRequest req) {
        return Result.ok(categoryService.create(req));
    }

    @Operation(summary = "后台编辑商品分类")
    @OperationLog(module = "后台分类管理", action = "编辑分类")
    @PutMapping("/categories/{id}")
    public Result<CategoryVO> updateCategory(
            @PathVariable("id") Long id,
            @Valid @RequestBody CategorySaveRequest req) {
        return Result.ok(categoryService.update(id, req));
    }

    @Operation(summary = "后台启用或禁用商品分类")
    @OperationLog(module = "后台分类管理", action = "变更分类状态")
    @PutMapping("/categories/{id}/status")
    public Result<CategoryVO> changeCategoryStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody CategoryStatusUpdateRequest req) {
        return Result.ok(categoryService.changeStatus(id, req.getStatus()));
    }

    @Operation(summary = "后台删除商品分类")
    @OperationLog(module = "后台分类管理", action = "删除分类")
    @DeleteMapping("/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable("id") Long id) {
        categoryService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "后台分页查询商品（含 Feign 创建人昵称回填）")
    @GetMapping("/products")
    public Result<PageResult<ProductAdminVO>> pageProducts(@ParameterObject ProductQuery query) {
        return Result.ok(productService.pageAdmin(query));
    }

    @Operation(summary = "后台新增商品（默认下架）")
    @OperationLog(module = "后台商品管理", action = "新增商品")
    @PostMapping("/products")
    public Result<ProductVO> createProduct(@Valid @RequestBody ProductSaveRequest req) {
        return Result.ok(productService.create(UserContext.getUserId(), req));
    }

    @Operation(summary = "后台编辑商品")
    @OperationLog(module = "后台商品管理", action = "编辑商品")
    @PutMapping("/products/{id}")
    public Result<ProductVO> updateProduct(
            @PathVariable("id") Long id,
            @Valid @RequestBody ProductSaveRequest req) {
        return Result.ok(productService.update(UserContext.getUserId(), id, req));
    }

    @Operation(summary = "后台上架或下架商品")
    @OperationLog(module = "后台商品管理", action = "上下架商品")
    @PutMapping("/products/{id}/status")
    public Result<ProductVO> changeProductStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody ProductStatusUpdateRequest req) {
        return Result.ok(productService.changeStatus(id, req.getStatus()));
    }

    @Operation(summary = "后台删除已下架商品")
    @OperationLog(module = "后台商品管理", action = "删除商品")
    @DeleteMapping("/products/{id}")
    public Result<Void> deleteProduct(@PathVariable("id") Long id) {
        productService.delete(id);
        return Result.ok();
    }
}
