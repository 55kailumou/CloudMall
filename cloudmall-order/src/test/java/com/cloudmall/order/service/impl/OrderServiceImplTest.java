package com.cloudmall.order.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.cloudmall.common.dto.internal.AddressSnapshotDTO;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.dto.internal.StockOperateRequest;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.order.dto.OrderCreateRequest;
import com.cloudmall.order.entity.CartItem;
import com.cloudmall.order.entity.Order;
import com.cloudmall.order.entity.OrderItem;
import com.cloudmall.order.feign.OperationFeignClient;
import com.cloudmall.order.feign.ProductFeignClient;
import com.cloudmall.order.feign.UserFeignClient;
import com.cloudmall.order.mapper.CartItemMapper;
import com.cloudmall.order.mapper.OrderItemMapper;
import com.cloudmall.order.mapper.OrderMapper;
import com.cloudmall.order.vo.OrderVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Order.class);
        TableInfoHelper.initTableInfo(assistant, OrderItem.class);
        TableInfoHelper.initTableInfo(assistant, CartItem.class);
    }

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private CartItemMapper cartItemMapper;
    @Mock
    private UserFeignClient userFeignClient;
    @Mock
    private ProductFeignClient productFeignClient;
    @Mock
    private OperationFeignClient operationFeignClient;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private OrderServiceImpl orderService;

    private AddressSnapshotDTO address() {
        return new AddressSnapshotDTO(1L, 2L, "张三", "13800000001", "广东省 深圳市 南山区", "科技园 1 栋 101");
    }

    private ProductSimpleDTO product(Long id, String name, String price, int stock) {
        return new ProductSimpleDTO(id, 1L, "数码", name, new BigDecimal(price), stock, 10, "https://img/" + id + ".png", 1);
    }

    private CartItem cartItem(Long id, Long productId, int quantity) {
        return new CartItem(id, 2L, productId, quantity, 1, LocalDateTime.now());
    }

    private Order unpaidOrder(String orderNo) {
        Order order = new Order();
        order.setId(500L);
        order.setOrderNo(orderNo);
        order.setUserId(2L);
        order.setTotalAmount(new BigDecimal("2999.00"));
        order.setDiscountAmount(new BigDecimal("20.00"));
        order.setPayAmount(new BigDecimal("2979.00"));
        order.setStatus(0);
        order.setExpireTime(LocalDateTime.now().plusMinutes(10));
        order.setCreateTime(LocalDateTime.now());
        order.setReceiverSnapshotJson("{\"id\":1,\"userId\":2,\"receiverName\":\"张三\"}");
        return order;
    }

    @Test
    @DisplayName("创建订单成功：扣库存、核销券、落库并计算应付金额")
    void createOrderSuccess() {
        when(userFeignClient.fetchAddressSnapshot(1L, 2L)).thenReturn(Result.ok(address()));
        when(cartItemMapper.selectList(any()))
                .thenReturn(List.of(cartItem(11L, 10L, 1), cartItem(12L, 20L, 2)));
        when(productFeignClient.batchGetProducts(any()))
                .thenReturn(Result.ok(List.of(product(10L, "手机", "1999.00", 50), product(20L, "耳机", "500.00", 50))));
        when(productFeignClient.deductStock(any())).thenReturn(Result.ok());
        when(operationFeignClient.useCoupon(anyLong(), eq(2L), any(), any())).thenReturn(Result.ok(new BigDecimal("20.00")));
        doAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(500L);
            return 1;
        }).when(orderMapper).insert(any(Order.class));
        when(orderItemMapper.insertBatch(any())).thenReturn(2);

        OrderCreateRequest request = new OrderCreateRequest();
        request.setAddressId(1L);
        request.setCouponRecordId(66L);

        OrderVO vo = orderService.createOrder(2L, request);

        assertEquals(500L, vo.getId());
        assertEquals(0, vo.getStatus());
        assertEquals(new BigDecimal("2999.00"), vo.getTotalAmount());
        assertEquals(new BigDecimal("20.00"), vo.getDiscountAmount());
        assertEquals(new BigDecimal("2979.00"), vo.getPayAmount());
        assertEquals(2, vo.getItems().size());
        verify(productFeignClient).deductStock(any(StockOperateRequest.class));
        verify(operationFeignClient).useCoupon(eq(66L), eq(2L), any(), eq(new BigDecimal("2999.00")));
        verify(cartItemMapper).deleteBatchIds(any());
    }

    @Test
    @DisplayName("落库失败时回滚库存并返还优惠券后抛出异常")
    void createOrderRollbackWhenInsertFails() {
        when(userFeignClient.fetchAddressSnapshot(1L, 2L)).thenReturn(Result.ok(address()));
        when(cartItemMapper.selectList(any())).thenReturn(List.of(cartItem(11L, 10L, 1)));
        when(productFeignClient.batchGetProducts(any()))
                .thenReturn(Result.ok(List.of(product(10L, "手机", "1999.00", 50))));
        when(productFeignClient.deductStock(any())).thenReturn(Result.ok());
        when(operationFeignClient.useCoupon(anyLong(), eq(2L), any(), any())).thenReturn(Result.ok(new BigDecimal("20.00")));
        when(orderMapper.insert(any(Order.class))).thenThrow(new RuntimeException("数据库连接断开"));
        when(productFeignClient.rollbackStock(any())).thenReturn(Result.ok());
        when(operationFeignClient.refundCoupon(anyLong(), any())).thenReturn(Result.ok());

        OrderCreateRequest request = new OrderCreateRequest();
        request.setAddressId(1L);
        request.setCouponRecordId(66L);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> orderService.createOrder(2L, request));

        assertEquals("数据库连接断开", ex.getMessage());
        verify(productFeignClient).rollbackStock(any(StockOperateRequest.class));
        verify(operationFeignClient).refundCoupon(eq(66L), any());
    }

    @Test
    @DisplayName("扣库存失败时不核销优惠券")
    void createOrderCouponNotUsedWhenStockDeductFails() {
        when(userFeignClient.fetchAddressSnapshot(1L, 2L)).thenReturn(Result.ok(address()));
        when(cartItemMapper.selectList(any())).thenReturn(List.of(cartItem(11L, 10L, 1)));
        when(productFeignClient.batchGetProducts(any()))
                .thenReturn(Result.ok(List.of(product(10L, "手机", "1999.00", 50))));
        when(productFeignClient.deductStock(any())).thenReturn(Result.fail(ErrorCode.INSUFFICIENT_STOCK, "库存不足"));

        OrderCreateRequest request = new OrderCreateRequest();
        request.setAddressId(1L);
        request.setCouponRecordId(66L);

        BusinessException ex = assertThrows(BusinessException.class, () -> orderService.createOrder(2L, request));

        assertEquals(ErrorCode.INSUFFICIENT_STOCK.getCode(), ex.getCode());
        verify(operationFeignClient, never()).useCoupon(anyLong(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("非待支付订单不能再次支付")
    void payOrderRejectsNonUnpaid() {
        Order order = unpaidOrder("CM202612140001");
        order.setStatus(1);
        when(orderMapper.selectOne(any())).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.payOrder(2L, "CM202612140001"));

        assertEquals(ErrorCode.INVALID_ORDER_STATE.getCode(), ex.getCode());
        verify(orderMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("支付他人订单被拒绝")
    void payOrderNotOwner() {
        when(orderMapper.selectOne(any())).thenReturn(unpaidOrder("CM202612140001"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderService.payOrder(3L, "CM202612140001"));

        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("取消订单回滚库存并返还优惠券")
    void cancelOrderRollbackStockAndCoupon() {
        Order order = unpaidOrder("CM202612140002");
        order.setCouponRecordId(66L);
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(orderMapper.update(any(), any())).thenReturn(1);
        when(orderItemMapper.selectList(any()))
                .thenReturn(List.of(new OrderItem(1L, 500L, "CM202612140002", 10L, "手机",
                        "https://img/10.png", new BigDecimal("1999.00"), 1, new BigDecimal("1999.00"))));
        when(productFeignClient.rollbackStock(any())).thenReturn(Result.ok());
        when(operationFeignClient.refundCoupon(anyLong(), any())).thenReturn(Result.ok());
        Order canceled = unpaidOrder("CM202612140002");
        canceled.setStatus(4);
        when(orderMapper.selectById(500L)).thenReturn(canceled);

        OrderVO vo = orderService.cancelOrder(2L, "CM202612140002");

        assertEquals(4, vo.getStatus());
        verify(productFeignClient).rollbackStock(any(StockOperateRequest.class));
        verify(operationFeignClient).refundCoupon(eq(66L), eq("CM202612140002"));
    }

    @Test
    @DisplayName("超时关单批量取消待支付订单")
    void cancelTimeoutOrders() {
        Order expired = unpaidOrder("CM202612140003");
        when(orderMapper.selectList(any())).thenReturn(List.of(expired));
        when(orderMapper.update(any(), any())).thenReturn(1);
        when(orderItemMapper.selectList(any())).thenReturn(List.of());

        int canceled = orderService.cancelTimeoutOrders();

        assertEquals(1, canceled);
        verify(productFeignClient, never()).rollbackStock(any());
    }

    @Test
    @DisplayName("个人中心订单概览统计待支付与待收货数量")
    void getUserOverview() {
        when(orderMapper.selectCount(any())).thenReturn(2L, 3L, 10L);

        var overview = orderService.getUserOverview(2L);

        assertEquals(2L, overview.getUnpaidCount());
        assertEquals(3L, overview.getToReceiveCount());
        assertEquals(10L, overview.getTotalOrderCount());
    }

    @Test
    @DisplayName("订单归属校验：订单不存在返回 false")
    void checkOrderOwnerNotFound() {
        when(orderMapper.selectOne(any())).thenReturn(null);
        assertEquals(false, orderService.checkOrderOwner("CM000", 2L));
    }

    @Test
    @DisplayName("每日统计非法日期抛出参数异常")
    void dailyStatsInvalidDate() {
        BusinessException ex = assertThrows(BusinessException.class, () -> orderService.getDailyStats("2026/12/14"));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("每日统计返回订单数、销售额与取消数")
    void dailyStats() {
        when(orderMapper.countByCreateDate(any())).thenReturn(8L);
        when(orderMapper.sumPaidAmountByPayDate(any())).thenReturn(new BigDecimal("1980.00"));
        when(orderMapper.countCanceledByCreateDate(any())).thenReturn(2L);

        var stats = orderService.getDailyStats("2026-12-14");

        assertEquals("2026-12-14", stats.get("date"));
        assertEquals(8L, stats.get("orderCount"));
        assertEquals(new BigDecimal("1980.00"), stats.get("paidAmount"));
        assertEquals(2L, stats.get("canceledCount"));
    }

    @Test
    @DisplayName("订单状态分布补全所有状态")
    void statusDistribution() {
        when(orderMapper.countGroupByStatus()).thenReturn(List.of(
                java.util.Map.of("status", 0, "total", 3L),
                java.util.Map.of("status", 1, "total", 2L)));

        var distribution = orderService.getStatusDistribution();

        assertEquals(5, distribution.size());
        assertEquals(3L, distribution.get(0).getCount());
        assertEquals(2L, distribution.get(1).getCount());
        assertEquals(0L, distribution.get(4).getCount());
    }
}
