package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 个人中心聚合的优惠券概览 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserCouponOverviewDTO implements Serializable {

    private long availableCount;
}
