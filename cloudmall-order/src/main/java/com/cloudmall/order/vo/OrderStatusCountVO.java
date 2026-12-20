package com.cloudmall.order.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单状态分布统计（ECharts 饼图数据项）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusCountVO {

    private Integer status;
    private String statusDesc;
    private long count;
}
