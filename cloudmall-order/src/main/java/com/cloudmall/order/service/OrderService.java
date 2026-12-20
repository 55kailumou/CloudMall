package com.cloudmall.order.service;

import com.cloudmall.common.result.PageResult;
import com.cloudmall.order.dto.OrderCreateRequest;
import com.cloudmall.order.vo.CheckoutPreviewVO;
import com.cloudmall.order.vo.OrderStatusCountVO;
import com.cloudmall.order.vo.OrderVO;
import com.cloudmall.common.dto.internal.UserOrderOverviewDTO;

import java.util.List;
import java.util.Map;

/**
 * 订单服务
 */
public interface OrderService {

    /** 结算确认页预览 */
    CheckoutPreviewVO preview(Long userId, Long addressId, List<Long> cartItemIds);

    /** 创建订单：校验地址 -> 扣减库存 -> 核销优惠券 -> 落库，失败显式补偿 */
    OrderVO createOrder(Long userId, OrderCreateRequest request);

    /** 模拟支付：0 -> 1 */
    OrderVO payOrder(Long userId, String orderNo);

    /** 用户取消订单：0 -> 4，回滚库存并返还优惠券 */
    OrderVO cancelOrder(Long userId, String orderNo);

    /** 确认收货：2 -> 3 */
    OrderVO receiveOrder(Long userId, String orderNo);

    /** 订单详情（admin=true 时跳过归属校验） */
    OrderVO getOrderDetail(Long userId, String orderNo, boolean admin);

    /** 我的订单分页 */
    PageResult<OrderVO> pageMyOrders(Long userId, long pageNum, long pageSize, Integer status);

    /** 后台订单分页（可按下单号检索） */
    PageResult<OrderVO> pageAdminOrders(long pageNum, long pageSize, Integer status, String keyword);

    /** 后台发货：1 -> 2 */
    OrderVO shipOrder(String orderNo);

    /** Quartz 超时关单，返回处理数量 */
    int cancelTimeoutOrders();

    /** 个人中心订单概览（供 user 服务聚合调用） */
    UserOrderOverviewDTO getUserOverview(Long userId);

    /** 校验订单归属（供 user 服务售后工单调用，订单不存在返回 false） */
    boolean checkOrderOwner(String orderNo, Long userId);

    /** 每日经营统计（供 operation 每日汇总任务调用） */
    Map<String, Object> getDailyStats(String date);

    /** 订单状态分布（后台 ECharts 饼图） */
    List<OrderStatusCountVO> getStatusDistribution();
}
