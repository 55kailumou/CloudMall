package com.cloudmall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudmall.common.dto.internal.AddressSnapshotDTO;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.dto.internal.StockOperateItemDTO;
import com.cloudmall.common.dto.internal.StockOperateRequest;
import com.cloudmall.common.dto.internal.UserOrderOverviewDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.order.dto.OrderCreateRequest;
import com.cloudmall.order.entity.CartItem;
import com.cloudmall.order.entity.Order;
import com.cloudmall.order.entity.OrderItem;
import com.cloudmall.order.enums.OrderStatus;
import com.cloudmall.order.feign.OperationFeignClient;
import com.cloudmall.order.feign.ProductFeignClient;
import com.cloudmall.order.feign.UserFeignClient;
import com.cloudmall.order.mapper.CartItemMapper;
import com.cloudmall.order.mapper.OrderItemMapper;
import com.cloudmall.order.mapper.OrderMapper;
import com.cloudmall.order.service.OrderService;
import com.cloudmall.order.util.OrderNoGenerator;
import com.cloudmall.order.vo.CartItemVO;
import com.cloudmall.order.vo.CheckoutPreviewVO;
import com.cloudmall.order.vo.OrderItemVO;
import com.cloudmall.order.vo.OrderStatusCountVO;
import com.cloudmall.order.vo.OrderVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单服务实现：包含订单状态机、Feign 跨服务调用与失败补偿、经营统计。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final CartItemMapper cartItemMapper;
    private final UserFeignClient userFeignClient;
    private final ProductFeignClient productFeignClient;
    private final OperationFeignClient operationFeignClient;
    private final ObjectMapper objectMapper;

    /** 待支付订单超时时间（分钟） */
    @Value("${order.pay-timeout-minutes:15}")
    private long payTimeoutMinutes = 15;

    // ------------------------------------------------------------------ 下单

    @Override
    public CheckoutPreviewVO preview(Long userId, Long addressId, List<Long> cartItemIds) {
        AddressSnapshotDTO address = requireAddress(userId, addressId);
        List<CartItem> cartItems = resolveCartItems(userId, cartItemIds);
        Map<Long, ProductSimpleDTO> productMap = loadProducts(cartItems.stream().map(CartItem::getProductId).distinct().toList());
        List<CartItemVO> items = new ArrayList<>(cartItems.size());
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem cartItem : cartItems) {
            ProductSimpleDTO product = productMap.get(cartItem.getProductId());
            CartItemVO vo = new CartItemVO();
            vo.setId(cartItem.getId());
            vo.setProductId(cartItem.getProductId());
            vo.setQuantity(cartItem.getQuantity());
            vo.setChecked(cartItem.getChecked());
            if (product != null) {
                BigDecimal unitPrice = product.getPrice() == null ? BigDecimal.ZERO : product.getPrice();
                BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
                vo.setProductName(product.getName());
                vo.setProductImage(product.getImageUrl());
                vo.setUnitPrice(unitPrice);
                vo.setSubtotal(subtotal);
                vo.setStock(product.getStock());
                vo.setProductStatus(product.getStatus());
                vo.setAvailable(product.getStatus() != null && product.getStatus() == 1
                        && product.getStock() != null && product.getStock() >= cartItem.getQuantity());
                if (Boolean.TRUE.equals(vo.getAvailable())) {
                    total = total.add(subtotal);
                }
            } else {
                vo.setSubtotal(BigDecimal.ZERO);
                vo.setAvailable(false);
                vo.setProductStatus(0);
            }
            items.add(vo);
        }
        return new CheckoutPreviewVO(address, items, total);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, OrderCreateRequest request) {
        if (request == null || request.getAddressId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "收货地址不能为空");
        }
        // 1. 校验收货地址（用户服务）
        AddressSnapshotDTO address = requireAddress(userId, request.getAddressId());
        // 2. 组装订单商品（商品服务），校验上架状态与库存
        List<CartItem> cartItems = resolveCartItems(userId, request.getCartItemIds());
        String orderNo = OrderNoGenerator.next();
        List<OrderItem> orderItems = buildOrderItems(orderNo, cartItems);
        BigDecimal totalAmount = orderItems.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        String snapshotJson = writeSnapshot(address);

        boolean stockDeducted = false;
        boolean couponUsed = false;
        BigDecimal discountAmount = BigDecimal.ZERO;
        try {
            // 3. 扣减库存（商品服务）
            unwrap(productFeignClient.deductStock(buildStockRequest(orderNo, orderItems)), "扣减库存");
            stockDeducted = true;
            // 4. 核销优惠券（运营服务）
            if (request.getCouponRecordId() != null) {
                discountAmount = unwrap(operationFeignClient.useCoupon(request.getCouponRecordId(), userId, orderNo, totalAmount),
                        "核销优惠券");
                if (discountAmount == null) {
                    discountAmount = BigDecimal.ZERO;
                }
                couponUsed = true;
            }
            // 5. 创建订单
            BigDecimal payAmount = totalAmount.subtract(discountAmount).max(BigDecimal.ZERO);
            LocalDateTime now = LocalDateTime.now();
            Order order = new Order();
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setTotalAmount(totalAmount);
            order.setDiscountAmount(discountAmount);
            order.setPayAmount(payAmount);
            order.setCouponRecordId(couponUsed ? request.getCouponRecordId() : null);
            order.setStatus(OrderStatus.UNPAID.getCode());
            order.setReceiverSnapshotJson(snapshotJson);
            order.setExpireTime(now.plusMinutes(payTimeoutMinutes));
            order.setCreateTime(now);
            orderMapper.insert(order);
            orderItems.forEach(item -> item.setOrderId(order.getId()));
            orderItemMapper.insertBatch(orderItems);
            // 6. 清理已下单的购物车项
            List<Long> cartItemIds = cartItems.stream().map(CartItem::getId).toList();
            if (!cartItemIds.isEmpty()) {
                cartItemMapper.deleteBatchIds(cartItemIds);
            }
            log.info("创建订单成功 orderNo={}, userId={}, total={}, discount={}, pay={}",
                    orderNo, userId, totalAmount, discountAmount, payAmount);
            return toVO(order, orderItems, address);
        } catch (RuntimeException ex) {
            // 显式补偿：回滚库存、返还优惠券（跨服务无本地事务）
            compensate(orderNo, couponUsed ? request.getCouponRecordId() : null, orderItems, stockDeducted);
            throw ex;
        }
    }

    // ------------------------------------------------------------------ 状态流转

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO payOrder(Long userId, String orderNo) {
        Order order = requireOrder(orderNo);
        checkOwner(order, userId);
        OrderStatus.UNPAID.assertCanTransitTo(OrderStatus.PAID);
        if (order.getStatus() != OrderStatus.UNPAID.getCode()) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "当前订单状态不允许支付");
        }
        if (order.getExpireTime() != null && order.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "订单已超时关闭，请重新下单");
        }
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.UNPAID.getCode())
                .set(Order::getStatus, OrderStatus.PAID.getCode())
                .set(Order::getPayTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "订单状态已变更，支付失败");
        }
        return loadDetail(order.getId(), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO cancelOrder(Long userId, String orderNo) {
        Order order = requireOrder(orderNo);
        checkOwner(order, userId);
        cancelUnpaidOrder(order);
        return loadDetail(order.getId(), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO receiveOrder(Long userId, String orderNo) {
        Order order = requireOrder(orderNo);
        checkOwner(order, userId);
        OrderStatus.of(order.getStatus()).assertCanTransitTo(OrderStatus.COMPLETED);
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.SHIPPED.getCode())
                .set(Order::getStatus, OrderStatus.COMPLETED.getCode()));
        if (rows == 0) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "订单状态已变更，确认收货失败");
        }
        return loadDetail(order.getId(), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO shipOrder(String orderNo) {
        Order order = requireOrder(orderNo);
        OrderStatus.of(order.getStatus()).assertCanTransitTo(OrderStatus.SHIPPED);
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.PAID.getCode())
                .set(Order::getStatus, OrderStatus.SHIPPED.getCode()));
        if (rows == 0) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "订单状态已变更，发货失败");
        }
        return loadDetail(order.getId(), true);
    }

    @Override
    public int cancelTimeoutOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<Order> expired = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.UNPAID.getCode())
                .lt(Order::getExpireTime, now)
                .orderByAsc(Order::getExpireTime)
                .last("LIMIT 100"));
        int canceled = 0;
        for (Order order : expired) {
            try {
                cancelUnpaidOrder(order);
                canceled++;
            } catch (BusinessException ex) {
                log.warn("超时关单跳过 orderNo={}, reason={}", order.getOrderNo(), ex.getMessage());
            } catch (Exception ex) {
                log.error("超时关单失败 orderNo={}", order.getOrderNo(), ex);
            }
        }
        if (canceled > 0) {
            log.info("Quartz 超时关单完成，本次关闭 {} 笔", canceled);
        }
        return canceled;
    }

    /**
     * 取消待支付订单：乐观更新状态后回滚库存并返还优惠券。
     */
    private void cancelUnpaidOrder(Order order) {
        if (order.getStatus() != OrderStatus.UNPAID.getCode()) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "仅待支付订单可取消");
        }
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.UNPAID.getCode())
                .set(Order::getStatus, OrderStatus.CANCELED.getCode()));
        if (rows == 0) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "订单状态已变更，取消失败");
        }
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, order.getId()));
        compensate(order.getOrderNo(), order.getCouponRecordId(), items, true);
        log.info("订单已取消 orderNo={}", order.getOrderNo());
    }

    // ------------------------------------------------------------------ 查询

    @Override
    public OrderVO getOrderDetail(Long userId, String orderNo, boolean admin) {
        Order order = requireOrder(orderNo);
        if (!admin) {
            checkOwner(order, userId);
        }
        return loadDetail(order.getId(), true);
    }

    @Override
    public PageResult<OrderVO> pageMyOrders(Long userId, long pageNum, long pageSize, Integer status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .eq(status != null, Order::getStatus, status)
                .orderByDesc(Order::getCreateTime)
                .orderByDesc(Order::getId);
        return pageOrders(new Page<>(pageNum, pageSize), wrapper, pageNum, pageSize);
    }

    @Override
    public PageResult<OrderVO> pageAdminOrders(long pageNum, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(status != null, Order::getStatus, status)
                .orderByDesc(Order::getCreateTime)
                .orderByDesc(Order::getId);
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(w -> {
                w.like(Order::getOrderNo, trimmed);
                try {
                    w.or().eq(Order::getUserId, Long.parseLong(trimmed));
                } catch (NumberFormatException ignored) {
                    // 关键字不是数字时仅按订单号模糊匹配
                }
            });
        }
        return pageOrders(new Page<>(pageNum, pageSize), wrapper, pageNum, pageSize);
    }

    private PageResult<OrderVO> pageOrders(Page<Order> page, LambdaQueryWrapper<Order> wrapper, long pageNum, long pageSize) {
        Page<Order> result = orderMapper.selectPage(page, wrapper);
        List<Order> orders = result.getRecords();
        if (orders.isEmpty()) {
            return PageResult.of(result.getTotal(), pageNum, pageSize, Collections.emptyList());
        }
        Map<Long, List<OrderItem>> itemMap = loadItemMap(orders.stream().map(Order::getId).toList());
        List<OrderVO> records = orders.stream()
                .map(order -> toVO(order, itemMap.getOrDefault(order.getId(), Collections.emptyList()),
                        parseSnapshot(order.getReceiverSnapshotJson())))
                .toList();
        return PageResult.of(result.getTotal(), pageNum, pageSize, records);
    }

    @Override
    public UserOrderOverviewDTO getUserOverview(Long userId) {
        long unpaid = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .eq(Order::getStatus, OrderStatus.UNPAID.getCode()));
        long toReceive = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .eq(Order::getStatus, OrderStatus.SHIPPED.getCode()));
        long total = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId));
        return new UserOrderOverviewDTO(unpaid, toReceive, total);
    }

    @Override
    public boolean checkOrderOwner(String orderNo, Long userId) {
        if (!StringUtils.hasText(orderNo) || userId == null) {
            return false;
        }
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, orderNo)
                .last("LIMIT 1"));
        return order != null && userId.equals(order.getUserId());
    }

    @Override
    public Map<String, Object> getDailyStats(String date) {
        LocalDate statDate;
        if (!StringUtils.hasText(date)) {
            statDate = LocalDate.now();
        } else {
            try {
                statDate = LocalDate.parse(date, DATE_FORMATTER);
            } catch (DateTimeParseException ex) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "日期格式须为 yyyy-MM-dd");
            }
        }
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("date", statDate.format(DATE_FORMATTER));
        stats.put("orderCount", orderMapper.countByCreateDate(statDate));
        BigDecimal paidAmount = orderMapper.sumPaidAmountByPayDate(statDate);
        stats.put("paidAmount", paidAmount == null ? BigDecimal.ZERO : paidAmount);
        stats.put("canceledCount", orderMapper.countCanceledByCreateDate(statDate));
        return stats;
    }

    @Override
    public List<OrderStatusCountVO> getStatusDistribution() {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (Map<String, Object> row : orderMapper.countGroupByStatus()) {
            Object statusValue = row.get("status");
            Object totalValue = row.get("total");
            if (statusValue == null || totalValue == null) {
                continue;
            }
            int status = Integer.parseInt(String.valueOf(statusValue));
            long total = Long.parseLong(String.valueOf(totalValue));
            counts.put(status, total);
        }
        List<OrderStatusCountVO> result = new ArrayList<>();
        for (OrderStatus status : OrderStatus.values()) {
            result.add(new OrderStatusCountVO(status.getCode(), status.getDesc(),
                    counts.getOrDefault(status.getCode(), 0L)));
        }
        return result;
    }

    // ------------------------------------------------------------------ 内部工具

    private OrderVO loadDetail(Long orderId, boolean withItems) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        List<OrderItem> items = withItems
                ? orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId))
                : Collections.emptyList();
        return toVO(order, items, parseSnapshot(order.getReceiverSnapshotJson()));
    }

    private Map<Long, List<OrderItem>> loadItemMap(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                        .in(OrderItem::getOrderId, orderIds))
                .stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
    }

    private OrderVO toVO(Order order, List<OrderItem> items, AddressSnapshotDTO snapshot) {
        List<OrderItemVO> itemVOs = items.stream().map(OrderItemVO::fromEntity).toList();
        return OrderVO.fromEntity(order, snapshot, itemVOs);
    }

    private AddressSnapshotDTO requireAddress(Long userId, Long addressId) {
        if (addressId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "收货地址不能为空");
        }
        AddressSnapshotDTO address = unwrap(userFeignClient.fetchAddressSnapshot(addressId, userId), "获取收货地址");
        if (address == null) {
            throw new BusinessException(ErrorCode.ADDRESS_NOT_FOUND);
        }
        return address;
    }

    private List<CartItem> resolveCartItems(Long userId, List<Long> cartItemIds) {
        List<CartItem> all = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .orderByAsc(CartItem::getId));
        if (all.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "购物车为空，请先添加商品");
        }
        if (cartItemIds != null && !cartItemIds.isEmpty()) {
            Set<Long> ids = new LinkedHashSet<>(cartItemIds);
            Map<Long, CartItem> map = all.stream().collect(Collectors.toMap(CartItem::getId, Function.identity()));
            List<CartItem> picked = new ArrayList<>(ids.size());
            for (Long id : ids) {
                CartItem item = map.get(id);
                if (item == null) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "部分购物车商品不存在，请刷新后重试");
                }
                picked.add(item);
            }
            return picked;
        }
        List<CartItem> checked = all.stream()
                .filter(item -> item.getChecked() != null && item.getChecked() == 1)
                .toList();
        if (checked.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请先勾选要结算的商品");
        }
        return checked;
    }

    private List<OrderItem> buildOrderItems(String orderNo, List<CartItem> cartItems) {
        Map<Long, ProductSimpleDTO> productMap = loadProducts(cartItems.stream().map(CartItem::getProductId).distinct().toList());
        List<OrderItem> items = new ArrayList<>(cartItems.size());
        for (CartItem cartItem : cartItems) {
            ProductSimpleDTO product = productMap.get(cartItem.getProductId());
            if (product == null) {
                throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND, "商品不存在或已被删除，请刷新购物车");
            }
            if (product.getStatus() == null || product.getStatus() != 1) {
                throw new BusinessException(ErrorCode.PRODUCT_OFF_SHELF, "商品「" + product.getName() + "」已下架");
            }
            if (product.getStock() == null || product.getStock() < cartItem.getQuantity()) {
                throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK,
                        "商品「" + product.getName() + "」库存不足，当前库存 " + product.getStock());
            }
            BigDecimal unitPrice = product.getPrice() == null ? BigDecimal.ZERO : product.getPrice();
            OrderItem item = new OrderItem();
            item.setOrderNo(orderNo);
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setProductImage(product.getImageUrl());
            item.setUnitPrice(unitPrice);
            item.setQuantity(cartItem.getQuantity());
            item.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity())));
            items.add(item);
        }
        return items;
    }

    private StockOperateRequest buildStockRequest(String orderNo, List<OrderItem> items) {
        List<StockOperateItemDTO> stockItems = items.stream()
                .map(item -> new StockOperateItemDTO(item.getProductId(), item.getQuantity()))
                .toList();
        return new StockOperateRequest(orderNo, stockItems);
    }

    /**
     * 补偿：尽力回滚库存并返还优惠券，失败仅记录错误日志，不改变主异常。
     */
    private void compensate(String orderNo, Long couponRecordId, List<OrderItem> items, boolean rollbackStock) {
        if (rollbackStock && items != null && !items.isEmpty()) {
            try {
                unwrap(productFeignClient.rollbackStock(buildStockRequest(orderNo, items)), "回滚库存");
                log.info("库存回滚成功 orderNo={}", orderNo);
            } catch (Exception ex) {
                log.error("库存回滚失败，需人工介入 orderNo={}, reason={}", orderNo, ex.getMessage(), ex);
            }
        }
        if (couponRecordId != null) {
            try {
                unwrap(operationFeignClient.refundCoupon(couponRecordId, orderNo), "返还优惠券");
                log.info("优惠券返还成功 orderNo={}, couponRecordId={}", orderNo, couponRecordId);
            } catch (Exception ex) {
                log.error("优惠券返还失败，需人工介入 orderNo={}, couponRecordId={}", orderNo, couponRecordId, ex);
            }
        }
    }

    private Map<Long, ProductSimpleDTO> loadProducts(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<ProductSimpleDTO> products = unwrap(productFeignClient.batchGetProducts(productIds), "查询商品信息");
        if (products == null || products.isEmpty()) {
            return Collections.emptyMap();
        }
        return products.stream().collect(Collectors.toMap(ProductSimpleDTO::getId, Function.identity(), (a, b) -> a));
    }

    private Order requireOrder(String orderNo) {
        if (!StringUtils.hasText(orderNo)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "订单号不能为空");
        }
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, orderNo)
                .last("LIMIT 1"));
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    private void checkOwner(Order order, Long userId) {
        if (userId == null || !userId.equals(order.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作该订单");
        }
    }

    private String writeSnapshot(AddressSnapshotDTO address) {
        try {
            return objectMapper.writeValueAsString(address);
        } catch (Exception ex) {
            log.warn("序列化收货地址快照失败，降级为空对象", ex);
            return "{}";
        }
    }

    private AddressSnapshotDTO parseSnapshot(String json) {
        if (!StringUtils.hasText(json) || "{}".equals(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, AddressSnapshotDTO.class);
        } catch (Exception ex) {
            log.warn("解析收货地址快照失败：{}", ex.getMessage());
            return null;
        }
    }

    /**
     * 统一解包 Feign 响应：失败时透传下游错误码与提示。
     */
    private <T> T unwrap(Result<T> result, String action) {
        if (result == null) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE, action + "失败：下游服务无响应");
        }
        if (result.getCode() != ErrorCode.SUCCESS.getCode()) {
            String message = StringUtils.hasText(result.getMessage()) ? result.getMessage() : action + "失败";
            throw new BusinessException(result.getCode(), message);
        }
        return result.getData();
    }
}
