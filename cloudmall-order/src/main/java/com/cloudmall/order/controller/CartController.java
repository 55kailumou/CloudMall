package com.cloudmall.order.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.order.dto.CartAddRequest;
import com.cloudmall.order.dto.CartCheckedRequest;
import com.cloudmall.order.service.CartService;
import com.cloudmall.order.vo.CartItemVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 购物车接口
 */
@Tag(name = "CloudMall-Cart", description = "购物车接口")
@RestController
@RequestMapping("/api/order/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @Operation(summary = "购物车列表")
    @GetMapping
    public Result<List<CartItemVO>> list() {
        return Result.ok(cartService.listMyCart(requireUid()));
    }

    @Operation(summary = "购物车商品数量")
    @GetMapping("/count")
    public Result<Long> count() {
        return Result.ok(cartService.countMyCart(requireUid()));
    }

    @Operation(summary = "加入购物车")
    @PostMapping
    @OperationLog(module = "购物车", action = "加入购物车")
    public Result<CartItemVO> add(@Valid @RequestBody CartAddRequest request) {
        return Result.ok(cartService.addToCart(requireUid(), request));
    }

    @Operation(summary = "修改购买数量")
    @PutMapping("/{cartItemId}/quantity")
    public Result<CartItemVO> updateQuantity(@PathVariable("cartItemId") Long cartItemId,
                                             @RequestParam("quantity") Integer quantity) {
        return Result.ok(cartService.updateQuantity(requireUid(), cartItemId, quantity));
    }

    @Operation(summary = "勾选/取消勾选单个商品")
    @PutMapping("/{cartItemId}/checked")
    public Result<CartItemVO> setChecked(@PathVariable("cartItemId") Long cartItemId,
                                         @Valid @RequestBody CartCheckedRequest request) {
        return Result.ok(cartService.setChecked(requireUid(), cartItemId, request.getChecked()));
    }

    @Operation(summary = "全选/全不选")
    @PutMapping("/checked")
    public Result<Void> setAllChecked(@Valid @RequestBody CartCheckedRequest request) {
        cartService.setAllChecked(requireUid(), request.getChecked());
        return Result.ok();
    }

    @Operation(summary = "删除购物车商品")
    @DeleteMapping("/{cartItemId}")
    @OperationLog(module = "购物车", action = "删除购物车商品")
    public Result<Void> remove(@PathVariable("cartItemId") Long cartItemId) {
        cartService.removeItem(requireUid(), cartItemId);
        return Result.ok();
    }

    private Long requireUid() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return userId;
    }
}
