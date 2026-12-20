package com.cloudmall.order.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.order.dto.OrderCreateRequest;
import com.cloudmall.order.service.OrderService;
import com.cloudmall.order.vo.CheckoutPreviewVO;
import com.cloudmall.order.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户订单接口
 */
@Tag(name = "CloudMall-Order", description = "订单接口")
@RestController
@RequestMapping("/api/order/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "结算确认页预览")
    @GetMapping("/preview")
    public Result<CheckoutPreviewVO> preview(@RequestParam("addressId") Long addressId,
                                             @RequestParam(value = "cartItemIds", required = false) List<Long> cartItemIds) {
        return Result.ok(orderService.preview(requireUid(), addressId, cartItemIds));
    }

    @Operation(summary = "创建订单")
    @PostMapping
    @OperationLog(module = "订单", action = "创建订单")
    public Result<OrderVO> create(@Valid @RequestBody OrderCreateRequest request) {
        return Result.ok(orderService.createOrder(requireUid(), request));
    }

    @Operation(summary = "我的订单分页")
    @GetMapping
    public Result<PageResult<OrderVO>> page(@RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
                                            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                            @RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(orderService.pageMyOrders(requireUid(), pageNum, pageSize, status));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{orderNo}")
    public Result<OrderVO> detail(@PathVariable("orderNo") String orderNo) {
        return Result.ok(orderService.getOrderDetail(requireUid(), orderNo, false));
    }

    @Operation(summary = "模拟支付")
    @PostMapping("/{orderNo}/pay")
    @OperationLog(module = "订单", action = "订单支付")
    public Result<OrderVO> pay(@PathVariable("orderNo") String orderNo) {
        return Result.ok(orderService.payOrder(requireUid(), orderNo));
    }

    @Operation(summary = "取消订单")
    @PostMapping("/{orderNo}/cancel")
    @OperationLog(module = "订单", action = "取消订单")
    public Result<OrderVO> cancel(@PathVariable("orderNo") String orderNo) {
        return Result.ok(orderService.cancelOrder(requireUid(), orderNo));
    }

    @Operation(summary = "确认收货")
    @PostMapping("/{orderNo}/receive")
    @OperationLog(module = "订单", action = "确认收货")
    public Result<OrderVO> receive(@PathVariable("orderNo") String orderNo) {
        return Result.ok(orderService.receiveOrder(requireUid(), orderNo));
    }

    private Long requireUid() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return userId;
    }
}
