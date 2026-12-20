package com.cloudmall.order.enums;

import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderStatusTest {

    @Test
    @DisplayName("待支付可流转到已支付与已取消")
    void unpaidCanTransitToPaidOrCanceled() {
        OrderStatus.UNPAID.assertCanTransitTo(OrderStatus.PAID);
        OrderStatus.UNPAID.assertCanTransitTo(OrderStatus.CANCELED);
    }

    @Test
    @DisplayName("待支付不能直接流转到已发货")
    void unpaidCannotSkipToShipped() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> OrderStatus.UNPAID.assertCanTransitTo(OrderStatus.SHIPPED));
        assertEquals(ErrorCode.INVALID_ORDER_STATE.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("已完成状态不允许任何流转")
    void completedIsTerminal() {
        for (OrderStatus target : OrderStatus.values()) {
            assertThrows(BusinessException.class, () -> OrderStatus.COMPLETED.assertCanTransitTo(target));
        }
    }

    @Test
    @DisplayName("已发货可流转到已完成")
    void shippedCanTransitToCompleted() {
        OrderStatus.SHIPPED.assertCanTransitTo(OrderStatus.COMPLETED);
    }

    @Test
    @DisplayName("状态码解析非法值抛出业务异常")
    void ofInvalidCodeThrows() {
        assertEquals(ErrorCode.INVALID_ORDER_STATE.getCode(),
                assertThrows(BusinessException.class, () -> OrderStatus.of(9)).getCode());
        assertThrows(BusinessException.class, () -> OrderStatus.of(null));
        assertEquals("已取消", OrderStatus.of(4).getDesc());
    }
}
