package com.cloudmall.user.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 个人中心跨服务聚合概览视图对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserOverviewVO {

    private UserVO user;
    private long addressCount;
    private long openTicketCount;
    private long unpaidOrderCount;
    private long toReceiveOrderCount;
    private long totalOrderCount;
    private long availableCouponCount;
    private boolean degraded;
}
