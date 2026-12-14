package com.cloudmall.order.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单号生成器：CM + yyyyMMdd + 6 位随机数，保证唯一索引冲突概率极低。
 */
public final class OrderNoGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private OrderNoGenerator() {
    }

    public static String next() {
        return "CM" + LocalDateTime.now().format(DATE_FORMATTER)
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}
