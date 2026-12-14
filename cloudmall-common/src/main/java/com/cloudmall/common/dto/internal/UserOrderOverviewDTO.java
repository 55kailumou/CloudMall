package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 个人中心聚合的订单概览 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserOrderOverviewDTO implements Serializable {

    private long unpaidCount;
    private long toReceiveCount;
    private long totalOrderCount;
}
