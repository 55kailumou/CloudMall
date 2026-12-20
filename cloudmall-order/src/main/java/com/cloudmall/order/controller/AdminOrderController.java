package com.cloudmall.order.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.annotation.RequireAdmin;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.order.service.OrderService;
import com.cloudmall.order.vo.OrderStatusCountVO;
import com.cloudmall.order.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 后台订单管理接口（仅管理员）
 */
@Tag(name = "CloudMall-AdminOrder", description = "后台订单管理接口")
@RestController
@RequestMapping("/api/order/admin/orders")
@RequireAdmin
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @Operation(summary = "后台订单分页查询")
    @GetMapping
    public Result<PageResult<OrderVO>> page(@RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
                                            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                            @RequestParam(value = "status", required = false) Integer status,
                                            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(orderService.pageAdminOrders(pageNum, pageSize, status, keyword));
    }

    @Operation(summary = "后台订单详情")
    @GetMapping("/{orderNo}")
    public Result<OrderVO> detail(@PathVariable("orderNo") String orderNo) {
        return Result.ok(orderService.getOrderDetail(null, orderNo, true));
    }

    @Operation(summary = "订单发货")
    @PostMapping("/{orderNo}/ship")
    @OperationLog(module = "订单管理", action = "订单发货")
    public Result<OrderVO> ship(@PathVariable("orderNo") String orderNo) {
        return Result.ok(orderService.shipOrder(orderNo));
    }

    @Operation(summary = "手动触发超时关单（演示用）")
    @PostMapping("/cancel-timeout")
    @OperationLog(module = "订单管理", action = "手动触发超时关单")
    public Result<Integer> cancelTimeout() {
        return Result.ok(orderService.cancelTimeoutOrders());
    }

    @Operation(summary = "订单状态分布统计")
    @GetMapping("/stats/status-distribution")
    public Result<List<OrderStatusCountVO>> statusDistribution() {
        return Result.ok(orderService.getStatusDistribution());
    }

    @Operation(summary = "每日经营统计")
    @GetMapping("/stats/daily")
    public Result<Map<String, Object>> daily(@RequestParam(value = "date", required = false) String date) {
        return Result.ok(orderService.getDailyStats(date));
    }
}
