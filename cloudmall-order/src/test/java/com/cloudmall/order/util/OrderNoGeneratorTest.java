package com.cloudmall.order.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderNoGeneratorTest {

    @Test
    @DisplayName("订单号格式为 CM + yyyyMMdd + 6位数字")
    void orderNoFormat() {
        String orderNo = OrderNoGenerator.next();
        assertTrue(orderNo.matches("CM\\d{14}"), "订单号格式不合法：" + orderNo);
        assertEquals(16, orderNo.length());
    }

    @Test
    @DisplayName("批量生成的订单号基本不重复")
    void orderNoUnique() {
        Set<String> numbers = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            numbers.add(OrderNoGenerator.next());
        }
        assertTrue(numbers.size() > 990, "订单号重复过多：" + numbers.size());
    }
}
